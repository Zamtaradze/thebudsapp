package ru.artyom.thebudsapp.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.artyom.thebudsapp.R
import java.io.File
import java.io.IOException
import java.util.UUID

class DeviceRepository internal constructor(
    context: Context,
    private val configStore: UserConfigStore = UserConfigStore.getInstance(context)
) {
    companion object {
        private const val MAX_MEDIA_BYTES = 50L * 1024 * 1024
        private const val MEDIA_DIRECTORY = "device_media"

        @Volatile
        private var instance: DeviceRepository? = null

        fun getInstance(context: Context): DeviceRepository = instance ?: synchronized(this) {
            instance ?: DeviceRepository(context.applicationContext).also { instance = it }
        }
    }

    private val appContext = context.applicationContext
    private val mutex = Mutex()
    private val _state = MutableStateFlow(DeviceCatalogState())
    val state = _state.asStateFlow()

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { reload() }
    }

    suspend fun reload() = withContext(Dispatchers.IO) {
        mutex.withLock {
            var userName = ""
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val config = configStore.read()
                userName = configStore.userName
                val devices = readCatalog(config.devices)
                _state.value = DeviceCatalogState(false, userName, devices)
            } catch (error: Exception) {
                Log.e("DeviceRepository", "Unable to read device catalog", error)
                _state.value = DeviceCatalogState(
                    loading = false,
                    userName = userName,
                    error = appContext.getString(R.string.device_error_catalog_read)
                )
            }
        }
    }

    suspend fun saveDevice(
        editingId: String?,
        displayName: String,
        bluetoothNames: List<String>,
        selectedMedia: Uri?
    ) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = requireLoadedState()
            val previous = current.devices.firstOrNull { it.id == editingId }
            require(editingId == null || previous != null) { appContext.getString(R.string.device_error_not_found) }
            val names = bluetoothNames.toList()
            val validation = validateDeviceNames(
                displayName, names, current.devices, knownDeviceList.flatMap { it.name }.toSet(), editingId
            )
            require(validation == null) { appContext.getString(requireNotNull(validation)) }
            require(selectedMedia != null || previous != null) { appContext.getString(R.string.device_error_media_required) }

            var importedFile: File? = null
            val devices = try {
                val imported = selectedMedia?.let { uri ->
                    val file = File(appContext.filesDir, "$MEDIA_DIRECTORY/${UUID.randomUUID()}.media")
                    importedFile = file
                    importMedia(uri, file)
                }
                val device = SavedDevice(
                    id = previous?.id ?: UUID.randomUUID().toString(),
                    displayName = displayName.trim(),
                    bluetoothNames = names,
                    mediaType = imported?.first ?: requireNotNull(previous).mediaType,
                    mediaFile = importedFile?.relativeTo(appContext.filesDir)?.invariantSeparatorsPath
                        ?: requireNotNull(previous).mediaFile,
                    originalFileName = imported?.second ?: requireNotNull(previous).originalFileName
                )
                val updated = if (previous == null) current.devices + device
                    else current.devices.map { if (it.id == editingId) device else it }
                writeCatalog(updated)
                updated
            } catch (error: Exception) {
                importedFile?.delete()
                throw error
            }
            _state.value = current.copy(devices = devices)
            if (importedFile != null && previous != null) mediaFile(previous).delete()
        }
    }

    suspend fun deleteDevice(id: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = requireLoadedState()
            val device = current.devices.firstOrNull { it.id == id } ?: return@withLock
            val devices = current.devices.filterNot { it.id == id }
            writeCatalog(devices)
            _state.value = current.copy(devices = devices)
            mediaFile(device).delete()
        }
    }

    fun mediaFile(device: SavedDevice): File {
        require(Regex("device_media/[a-f0-9-]+\\.media").matches(device.mediaFile)) {
            appContext.getString(R.string.device_error_media_path)
        }
        return File(appContext.filesDir, device.mediaFile)
    }

    private fun requireLoadedState(): DeviceCatalogState {
        val current = _state.value
        check(!current.loading && current.error == null) { appContext.getString(R.string.device_error_catalog_unavailable) }
        return current
    }

    private fun readCatalog(devices: List<SavedDevice>): List<SavedDevice> {
        val validated = mutableListOf<SavedDevice>()
        devices.forEach { device ->
            require(device.id.isNotBlank() && validated.none { it.id == device.id })
            require(validateDeviceNames(device.displayName, device.bluetoothNames, validated, emptySet()) == null)
            mediaFile(device)
            validated += device
        }
        return validated
    }

    private suspend fun writeCatalog(devices: List<SavedDevice>) {
        configStore.update { it.copy(devices = devices) }
    }

    private fun importMedia(uri: Uri, destination: File): Pair<DeviceMediaType, String> {
        check(destination.parentFile?.isDirectory == true || destination.parentFile?.mkdirs() == true) {
            appContext.getString(R.string.device_error_media_directory)
        }
        val resolver = appContext.contentResolver
        val originalName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: appContext.getString(R.string.device_media_default_name)
        val input = resolver.openInputStream(uri) ?: throw IOException(appContext.getString(R.string.device_error_media_open))
        input.use { source ->
            destination.outputStream().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0L
                while (true) {
                    val count = source.read(buffer)
                    if (count == -1) break
                    total += count
                    require(total <= MAX_MEDIA_BYTES) { appContext.getString(R.string.device_error_media_size) }
                    output.write(buffer, 0, count)
                }
                require(total > 0) { appContext.getString(R.string.device_error_media_empty) }
            }
        }

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(destination.path, options)
        if (options.outWidth > 0 && options.outHeight > 0) {
            return DeviceMediaType.IMAGE to originalName
        }
        val validVideo = runCatching {
            MediaMetadataRetriever().use { retriever ->
                retriever.setDataSource(destination.path)
                val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                width > 0 && height > 0
            }
        }.getOrDefault(false)
        require(validVideo) { appContext.getString(R.string.device_error_media_invalid) }
        return DeviceMediaType.VIDEO to originalName
    }
}

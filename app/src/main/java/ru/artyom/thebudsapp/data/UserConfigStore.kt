package ru.artyom.thebudsapp.data

import android.content.Context
import android.provider.Settings
import android.util.AtomicFile
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import ru.artyom.thebudsapp.R
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.UUID

data class UserConfigState(
    val loading: Boolean = true,
    val config: AppConfig = AppConfig(),
    val error: Int? = null
)

class UserConfigStore internal constructor(context: Context) {
    companion object {
        private const val USER_NAME_KEY = "user_name"
        private const val CATALOG_PREFIX_KEY = "catalog_prefix"

        @Volatile
        private var instance: UserConfigStore? = null

        fun getInstance(context: Context): UserConfigStore = instance ?: synchronized(this) {
            instance ?: UserConfigStore(context.applicationContext).also {
                instance = it
                it.loadAsync()
            }
        }
    }

    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("device_catalog", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    // Keep IO distinct so undispatched submissions still move file operations off the caller thread.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(UserConfigState())
    val state = _state.asStateFlow()

    @Volatile
    var userName: String = ""
        private set

    suspend fun read(): AppConfig = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                userName = initializeCatalogPrefix()
                AppConfigJson.decode(readJson(userName)).also {
                    _state.value = UserConfigState(loading = false, config = it)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = _state.value.copy(loading = false, error = R.string.config_error_read)
                throw error
            }
        }
    }

    suspend fun update(change: (AppConfig) -> AppConfig): AppConfig = mutex.withLock {
        withContext(Dispatchers.IO) {
            try {
                userName = initializeCatalogPrefix()
                val document = readJson(userName)
                val updated = change(AppConfigJson.decode(document))
                val serialized = AppConfigJson.encodeUpdate(document, updated)
                writeJson(userName, serialized)
                _state.value = UserConfigState(loading = false, config = updated)
                updated
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = _state.value.copy(loading = false, error = R.string.config_error_save)
                throw error
            }
        }
    }

    // Enter the mutex before dispatch so successive property assignments keep their submission order.
    fun updateAsync(change: (AppConfig) -> AppConfig) = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            update(change)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("UserConfigStore", "Unable to save app config", error)
        }
    }

    private fun loadAsync() = scope.launch {
        try {
            read()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("UserConfigStore", "Unable to read app config", error)
        }
    }

    private fun initializeCatalogPrefix(): String {
        preferences.getString(CATALOG_PREFIX_KEY, null)?.let { return it }
        val androidId = Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        val prefix = androidId?.takeIf { validateCatalogUserName(it) == null }
            ?: UUID.randomUUID().toString()
        val legacyName = preferences.getString(USER_NAME_KEY, null)?.takeIf(String::isNotEmpty)
        val document = readJson(legacyName ?: prefix)
        AppConfigJson.decode(document)
        if (legacyName != null && legacyName != prefix && configFile(prefix).exists()) {
            require(Json.parseToJsonElement(readJson(prefix)) == Json.parseToJsonElement(document)) {
                appContext.getString(R.string.device_error_catalog_exists)
            }
        }
        // Keep the legacy config until both the new file and its preference are saved.
        writeJson(prefix, document)
        if (!preferences.edit().putString(CATALOG_PREFIX_KEY, prefix).remove(USER_NAME_KEY).commit()) {
            preferences.edit().remove(CATALOG_PREFIX_KEY).putString(USER_NAME_KEY, legacyName).commit()
            throw IOException(appContext.getString(R.string.device_error_catalog_initialize))
        }
        if (legacyName != null && legacyName != prefix) AtomicFile(configFile(legacyName)).delete()
        return prefix
    }

    private fun configFile(userName: String): File {
        require(validateCatalogUserName(userName) == null) {
            appContext.getString(R.string.device_error_user_name_invalid)
        }
        return File(appContext.filesDir, "${userName}_config.json")
    }

    private fun readJson(userName: String): String {
        val file = AtomicFile(configFile(userName))
        val input = try {
            file.openRead()
        } catch (error: FileNotFoundException) {
            if (file.baseFile.exists()) throw error
            return AppConfigJson.encode(AppConfig())
        }
        return input.bufferedReader().use { it.readText() }
    }

    private fun writeJson(userName: String, document: String) {
        val file = AtomicFile(configFile(userName))
        val stream = file.startWrite()
        try {
            stream.write(document.toByteArray(Charsets.UTF_8))
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }
}

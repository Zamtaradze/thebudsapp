package ru.artyom.thebudsapp.ui

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.artyom.thebudsapp.R
import ru.artyom.thebudsapp.data.DeviceMediaType
import ru.artyom.thebudsapp.data.SavedDevice
import ru.artyom.thebudsapp.data.knownDeviceList
import ru.artyom.thebudsapp.data.loadDeviceImage
import ru.artyom.thebudsapp.data.validateDeviceNames
import java.io.File

@Composable
fun DeviceSettingsContent(devicesViewModel: DevicesViewModel = viewModel()) {
    val catalog by devicesViewModel.catalog.collectAsState()
    val busy by devicesViewModel.busy.collectAsState()
    val error by devicesViewModel.error.collectAsState()
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val editable = !busy && !catalog.loading && catalog.error == null

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(dimensionResource(R.dimen.padding_small)),
    ) {
        if (catalog.loading || busy) {
            item { CircularProgressIndicator() }
        }
        catalog.error?.let { message ->
            item {
                Text(message, color = MaterialTheme.colorScheme.error)
                TextButton(enabled = !busy, onClick = devicesViewModel::reload) { Text(stringResource(R.string.device_retry_loading)) }
            }
        }
        if (!showEditor) {
            error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
        }
        item(key = "builtin_devices") {
            DeviceSection(title = stringResource(R.string.devices_builtin), initiallyExpanded = true) {
                knownDeviceList.forEach { device ->
                    key(device.name.first()) {
                        DeviceCard(title = device.name.first(), names = device.name, source = null/*, source = stringResource(R.string.device_source_builtin)*/) {
                            val resourceId = device.video ?: device.image
                            if (resourceId != null) {
                                val context = LocalContext.current
                                DeviceMediaPreview(
                                    Uri.parse("android.resource://${context.packageName}/$resourceId"),
                                    if (device.video != null) DeviceMediaType.VIDEO else DeviceMediaType.IMAGE
                                )
                            }
                        }
                    }
                }
            }
        }
        item(key = "custom_devices") {
            DeviceSection(title = stringResource(R.string.devices_custom), initiallyExpanded = true) {
                catalog.devices.forEach { device ->
                    key(device.id) {
                        DeviceCard(title = device.displayName, names = device.bluetoothNames, source = stringResource(R.string.device_source_custom)) {
                            val file = devicesViewModel.repository.mediaFile(device)
                            Text(device.originalFileName)
                            if (file.isFile) {
                                DeviceMediaPreview(Uri.fromFile(file), device.mediaType, file)
                            } else {
                                Text(stringResource(R.string.device_missing_media), color = MaterialTheme.colorScheme.error)
                            }
                            Row {
                                TextButton(enabled = editable, onClick = {
                                    editingId = device.id
                                    devicesViewModel.clearError()
                                    showEditor = true
                                }) { Text(stringResource(R.string.device_edit)) }
                                TextButton(enabled = editable, onClick = { deletingId = device.id }) { Text(stringResource(R.string.device_delete)) }
                            }
                        }
                    }
                }
                AddDeviceButton(enabled = editable) {
                    editingId = null
                    devicesViewModel.clearError()
                    showEditor = true
                }
            }
        }
    }

    if (showEditor) {
        DeviceEditor(
            device = catalog.devices.firstOrNull { it.id == editingId },
            devices = catalog.devices,
            busy = busy,
            error = error,
            onDismiss = { if (!busy) showEditor = false },
            onSave = { title, names, uri ->
                devicesViewModel.saveDevice(editingId, title, names, uri) { showEditor = false }
            }
        )
    }
    deletingId?.let { id ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            title = { Text(stringResource(R.string.device_delete_title)) },
            text = { Text(stringResource(R.string.device_delete_message)) },
            confirmButton = {
                TextButton(enabled = editable, onClick = {
                    devicesViewModel.deleteDevice(id)
                    deletingId = null
                }) { Text(stringResource(R.string.device_delete)) }
            },
            dismissButton = { TextButton(onClick = { deletingId = null }) { Text(stringResource(R.string.device_cancel)) } }
        )
    }
}

@Composable
private fun AddDeviceButton(enabled: Boolean, onClick: () -> Unit) {
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        FilledTonalIconButton(
            enabled = enabled && !rotation.isRunning,
            onClick = {
                scope.launch {
                    rotation.animateTo(rotation.value + 180f, animationSpec = tween(250))
                    onClick()
                }
            }
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.device_add),
                modifier = Modifier.rotate(rotation.value)
            )
        }
    }
}

@Composable
private fun DeviceCard(title: String, names: List<String>, source: String?, content: @Composable () -> Unit) {
    DeviceSection(title) {
        if(source != null)
            Text(source, style = MaterialTheme.typography.labelMedium)
        Text(names.joinToString("\n"))
        content()
    }
}

@Composable
private fun DeviceSection(title: String, initiallyExpanded: Boolean = false, content: @Composable () -> Unit) {
    val expanded = rememberSaveable { mutableStateOf(initiallyExpanded) }
    // AnimatedVisibility owns the height; a second size animation would lag behind it.
    ExpandableSection(sectionName = title, isExpanded = expanded, animateSizeChanges = false) {
        AnimatedVisibility(
            visible = expanded.value,
            enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(500)) + fadeIn(tween(300)),
            exit = shrinkVertically(shrinkTowards = Alignment.Top),//, animationSpec =  tween(500)) + fadeOut(tween(300)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(dimensionResource(R.dimen.padding_small)),
                //verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun DeviceEditor(
    device: SavedDevice?,
    devices: List<SavedDevice>,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (String, List<String>, Uri?) -> Unit
) {
    val context = LocalContext.current
    var title by rememberSaveable(device?.id) { mutableStateOf(device?.displayName.orEmpty()) }
    var namesText by rememberSaveable(device?.id) { mutableStateOf(device?.bluetoothNames?.joinToString("\n").orEmpty()) }
    var selectedUri by rememberSaveable(device?.id) { mutableStateOf<String?>(null) }
    var selectedVideo by rememberSaveable(device?.id) { mutableStateOf(false) }
    var pairedNames by remember { mutableStateOf<List<String>?>(null) }
    var selectionError by remember { mutableStateOf<Int?>(null) }
    val names = namesText.lines().filter(String::isNotBlank)
    val validation = validateDeviceNames(title, names, devices, knownDeviceList.flatMap { it.name }.toSet(), device?.id)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri.toString()
            selectedVideo = context.contentResolver.getType(uri)?.startsWith("video/") == true
        }
    }
    val loadPairedDevices = {
        try {
            val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            pairedNames = adapter?.bondedDevices?.mapNotNull { it.name }?.distinct()?.sorted().orEmpty()
            selectionError = null
        } catch (error: SecurityException) {
            selectionError = R.string.device_error_bluetooth_permission
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) loadPairedDevices() else selectionError = R.string.device_error_bluetooth_permission_or_manual
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (device == null) R.string.device_add else R.string.device_edit_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.device_display_name)) },
                    enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = namesText, onValueChange = { namesText = it }, label = { Text(stringResource(R.string.device_bluetooth_names)) },
                    supportingText = { Text(stringResource(R.string.device_bluetooth_names_hint)) },
                    enabled = !busy, modifier = Modifier.fillMaxWidth()
                )
                TextButton(enabled = !busy, onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                        loadPairedDevices()
                    } else {
                        permission.launch(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                }) { Text(stringResource(R.string.device_select_paired)) }
                TextButton(enabled = !busy, onClick = { picker.launch(arrayOf("image/*", "video/*")) }) {
                    Text(stringResource(if (selectedUri == null && device == null) R.string.device_select_media else R.string.device_replace_media))
                }
                Text(if (selectedUri != null) stringResource(R.string.device_media_selected)
                    else device?.originalFileName ?: stringResource(R.string.device_media_size_hint))
                selectedUri?.let {
                    if (selectedVideo) {
                        Text(stringResource(R.string.device_video_preview_hint))
                    } else {
                        DeviceMediaPreview(Uri.parse(it), DeviceMediaType.IMAGE)
                    }
                }
                if (validation != null) Text(stringResource(validation), color = MaterialTheme.colorScheme.error)
                selectionError?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (busy) CircularProgressIndicator()
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && validation == null && (selectedUri != null || device != null), onClick = {
                onSave(title, names, selectedUri?.let(Uri::parse))
            }) { Text(stringResource(R.string.device_save)) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.device_cancel)) } }
    )
    pairedNames?.let { availableNames ->
        AlertDialog(
            onDismissRequest = { pairedNames = null },
            title = { Text(stringResource(R.string.device_paired_title)) },
            text = {
                if (availableNames.isEmpty()) {
                    Text(stringResource(R.string.device_paired_empty))
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(availableNames) { name ->
                            Text(name, modifier = Modifier.fillMaxWidth().clickable {
                                namesText = (namesText.lines().filter(String::isNotBlank) + name).distinct().joinToString("\n")
                                if (title.isBlank()) title = name
                                pairedNames = null
                            }.padding(12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pairedNames = null }) { Text(stringResource(R.string.device_close)) } }
        )
    }
}

@Composable
private fun DeviceMediaPreview(uri: Uri, type: DeviceMediaType, file: File? = null) {
    val context = LocalContext.current

    if (type == DeviceMediaType.VIDEO) {
        key(uri) {
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(180.dp).clipToBounds(),
                factory = {
                    // TextureView keeps video clipping in the same view tree as the animated card.
                    (LayoutInflater.from(it).inflate(R.layout.device_video_preview, null) as PlayerView).apply {
                        player = ExoPlayer.Builder(it).build().apply {
                            setMediaItem(MediaItem.fromUri(uri))
                            prepare()
                            playWhenReady = true
                        }
                    }
                },
                onReset = null,
                onRelease = { view ->
                    val player = view.player
                    view.player = null
                    player?.release()
                }
            )
        }
    } else {
        val image by produceState<Result<Drawable>?>(null, context, uri, file) {
            value = null
            value = withContext(Dispatchers.IO) {
                runCatching {
                    if (file != null) loadDeviceImage(file)
                    else loadDeviceImage(context, uri)
                }.onFailure { Log.w("DeviceMediaPreview", "Unable to load image: $uri", it) }
            }
        }
        val drawable = image?.getOrNull()
        if (drawable != null) {
            val description = stringResource(R.string.device_media_description)
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(180.dp).clipToBounds(),
                factory = { DeviceImageView(it) },
                update = {
                    it.contentDescription = description
                    it.setImageDrawable(drawable)
                },
                onReset = null,
                onRelease = { it.setImageDrawable(null) }
            )
        } else {
            Text(stringResource(if (image == null) R.string.device_image_loading else R.string.device_image_loading_failed))
        }
    }
}

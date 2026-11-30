package ru.artyom.thebudsapp.data

import androidx.annotation.StringRes
import kotlinx.serialization.Serializable
import ru.artyom.thebudsapp.R

enum class DeviceMediaType {
    IMAGE,
    VIDEO
}

@Serializable(with = SavedDeviceSerializer::class)
data class SavedDevice(
    val id: String,
    val displayName: String,
    val bluetoothNames: List<String>,
    val mediaType: DeviceMediaType,
    val mediaFile: String,
    val originalFileName: String
)

data class DeviceCatalogState(
    val loading: Boolean = true,
    val userName: String = "",
    val devices: List<SavedDevice> = emptyList(),
    val error: String? = null
)

@StringRes
fun validateDeviceNames(
    displayName: String,
    bluetoothNames: List<String>,
    devices: List<SavedDevice>,
    builtInNames: Set<String>,
    editingId: String? = null
): Int? {
    if (displayName.isBlank()) return R.string.device_error_name_required
    if (bluetoothNames.isEmpty() || bluetoothNames.any(String::isBlank)) {
        return R.string.device_error_bluetooth_name_required
    }
    if (bluetoothNames.distinct().size != bluetoothNames.size) {
        return R.string.device_error_duplicate_bluetooth_names
    }
    if (bluetoothNames.any { it in builtInNames }) {
        return R.string.device_error_builtin_name_conflict
    }
    val usedNames = devices.filter { it.id != editingId }.flatMap { it.bluetoothNames }.toSet()
    if (bluetoothNames.any { it in usedNames }) {
        return R.string.device_error_custom_name_conflict
    }
    return null
}

@StringRes
fun validateCatalogUserName(value: String): Int? {
    if (value.isBlank()) return R.string.device_error_user_name_required
    if (value.length > 64 || value.any { !it.isLetterOrDigit() && it != '-' && it != '_' }) {
        return R.string.device_error_user_name_format
    }
    return null
}

package ru.artyom.thebudsapp.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.artyom.thebudsapp.R
import ru.artyom.thebudsapp.data.DeviceRepository

class DevicesViewModel(application: Application) : AndroidViewModel(application) {
    val repository = DeviceRepository.getInstance(application)
    val catalog = repository.state
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun clearError() {
        _error.value = null
    }

    fun saveDevice(
        id: String?,
        displayName: String,
        bluetoothNames: List<String>,
        media: Uri?,
        onSaved: () -> Unit
    ) = perform {
        repository.saveDevice(id, displayName, bluetoothNames, media)
        onSaved()
    }

    fun deleteDevice(id: String) = perform { repository.deleteDevice(id) }

    fun reload() = perform { repository.reload() }

    private fun perform(operation: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        _error.value = null
        viewModelScope.launch {
            try {
                operation()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _error.value = error.message ?: getApplication<Application>().getString(R.string.device_error_save)
            } finally {
                _busy.value = false
            }
        }
    }
}

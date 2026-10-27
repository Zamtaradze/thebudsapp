package ru.artyom.thebudsapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch


class BudsAppViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(appUiState(loading = false))
    val uiState: StateFlow<appUiState> = _uiState.asStateFlow()

    init {
        initialiseUIState();
    }

    private fun initialiseUIState(){
        viewModelScope.launch {
            _uiState.value =
                appUiState(
                    loading = false,
                    )
        }
    }

}



data class appUiState(
    val loading : Boolean,
    val error: String? = null,
)
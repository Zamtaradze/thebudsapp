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
    //private val _showDialogEvent = MutableLiveData<>

    init {
        initialiseUIState();
    }

    private fun initialiseUIState(){
        viewModelScope.launch {
            _uiState.value =
                appUiState(
                    loading = false,
                    //showDialogStates = listOf(mutableStateOf(false))
                    )
        }
    }

    /*fun OpenDialog(paramlist:  List<TuneParams<Any>>, DialogInvoc: @Composable () -> Unit){
        viewModelScope.launch {
            paramlist.forEachIndexed { index, content ->
                //if (appUiState.showDialogStates[index].value == true) {
                if(appUiState){
                    //SelectionDialog(paramlist[index], showDialogStates[index]);
                    //DialogInvoc(paramlist[index], showDialogStates[index]);
                    DialogInvoc();
                }
            }

        }
    }*/

}



data class appUiState(
    //val givenServiceStatus: Boolean = false
    //val refreshState: MutableState<Boolean> = mutableStateOf(false),
    val loading : Boolean,
    val error: String? = null,
    //val showDialogStates : List<MutableState<Boolean>> = emptyList()

)
package ru.artyom.thebudsapp.data

import androidx.annotation.StringRes
import androidx.compose.runtime.MutableState

data class TuneParams<T>(
    val title: String,
    val id: Int,
    var specificParam: T,
    @StringRes val titleRes: Int? = null
)

data class ParamGroups(
    val id: Int,
    val title: String,
    val group: List<TuneParams<Any>>,
    var expandState: MutableState<Boolean>,
    @StringRes val titleRes: Int? = null
)

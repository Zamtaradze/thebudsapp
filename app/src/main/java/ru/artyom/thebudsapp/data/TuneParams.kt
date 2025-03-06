package ru.artyom.thebudsapp.data

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color

data class TuneParams<T> (val title: String, val id: Int, var specificParam: T)

//TODO:
val ColumnPopUpParams:List<TuneParams<Any>> = listOf(
    TuneParams("PopUp Цвет", 18, mutableStateOf(Color.White)),
    TuneParams("PopUp Масштаб", 19, mutableStateOf(1)),
    TuneParams("Непрозрачность", 20, mutableStateOf(100.0f)),
    TuneParams("Скорость появления", 21, mutableStateOf(350.0f)),
    TuneParams("Булин", 31, mutableStateOf(false)),
)

val OtherParams:List<TuneParams<Any>> = listOf(
    TuneParams("Цвет", 22, mutableStateOf(Color.White)),
    TuneParams("Масштаб", 23, mutableStateOf(1)),
    TuneParams("Непрозрачность", 24, mutableStateOf(100.0)),
    TuneParams("Скорость", 25, mutableStateOf(350.0)),
)


data class ParamGroups(val id: Int, val  title: String, val group: List<TuneParams<Any>>, var expandState: MutableState<Boolean>)

var tuneTypes = listOf(
    ParamGroups(1, "PopUp Параметры", ColumnPopUpParams, mutableStateOf(true)),
    ParamGroups(2, "Другие Параметры", OtherParams, mutableStateOf(true)),
    )

//==========================
var PingServerResults:List<TuneParams<Any>> = listOf(
    TuneParams("Проверить GET запрос", 32, RestType.GET),
    TuneParams("Проверить POST запрос", 33, RestType.POST),
)

var SettingsTypes = listOf(
    ParamGroups(1, "Проверить соединение с сервером", PingServerResults, mutableStateOf(true)),
)
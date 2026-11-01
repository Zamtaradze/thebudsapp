package ru.artyom.thebudsapp.data

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import ru.artyom.thebudsapp.R

class TuneParamsAdapter(
    private val state: State<UserConfigState>,
    private val update: ((AppConfig) -> AppConfig) -> Unit
) {
    val blurredBackground = bind(TuneConfig::blurredBackground) { config, value -> config.copy(blurredBackground = value) }
    val color = bind(TuneConfig::color) { config, value -> config.copy(color = value) }
    val scale = bind(TuneConfig::scale) { config, value -> config.copy(scale = value) }
    val opacity = bind(TuneConfig::opacity) { config, value -> config.copy(opacity = value) }
    val animationSpeed = bind(TuneConfig::animationSpeed) { config, value -> config.copy(animationSpeed = value) }

    val groups = listOf(
        ParamGroups(1, "", listOf<TuneParams<Any>>(
            TuneParams("", 0, blurredBackground, titleRes = R.string.blurred_glass_effect)
        ), mutableStateOf(true), titleRes = R.string.popup_props),
        ParamGroups(2, "Другие Параметры", listOf<TuneParams<Any>>(
            TuneParams("Цвет", 22, color),
            TuneParams("Масштаб", 23, scale),
            TuneParams("Непрозрачность", 24, opacity),
            TuneParams("Скорость", 25, animationSpeed)
        ), mutableStateOf(false))
    )

    private fun <T> bind(
        read: (TuneConfig) -> T,
        change: (TuneConfig, T) -> TuneConfig
    ): MutableState<T> = object : MutableState<T> {
        override var value: T
            get() = read(state.value.config.tuneParams)
            set(value) {
                update { current -> current.copy(tuneParams = change(current.tuneParams, value)) }
            }

        override fun component1(): T = value
        override fun component2(): (T) -> Unit = { value = it }
    }
}

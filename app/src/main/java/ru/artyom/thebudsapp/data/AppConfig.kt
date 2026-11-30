package ru.artyom.thebudsapp.data

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppConfig(
    @Required val schemaVersion: Int = 1,
    @Required val devices: List<SavedDevice> = emptyList(),
    val tuneParams: TuneConfig = TuneConfig()
)

@Serializable
data class TuneConfig(
    @SerialName("0") val blurredBackground: Boolean = true,
    @SerialName("22") @Serializable(with = ColorSerializer::class) val color: Color = Color.White,
    @SerialName("23") val scale: Int = 1,
    @SerialName("24") val opacity: Double = 100.0,
    @SerialName("25") val animationSpeed: Double = 350.0
)

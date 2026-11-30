package ru.artyom.thebudsapp.data

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

object AppConfigJson {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun decode(document: String): AppConfig = json.decodeFromString<AppConfig>(document).also {
        require(it.schemaVersion == 1) { "Unknown app config version" }
    }

    fun encode(config: AppConfig): String {
        require(config.schemaVersion == 1) { "Unknown app config version" }
        return json.encodeToString(config)
    }

    internal fun encodeUpdate(document: String, config: AppConfig): String {
        val previous = decode(document)
        require(config.schemaVersion == 1) { "Unknown app config version" }
        val original = json.parseToJsonElement(document).jsonObject
        val encoded = json.encodeToJsonElement(config).jsonObject
        val fields = (original + encoded).toMutableMap()
        // Preserve fields from newer app versions, including untouched device records.
        if (config.devices == previous.devices) fields["devices"] = original.getValue("devices")
        fields["tuneParams"] = JsonObject(
            original["tuneParams"]?.jsonObject.orEmpty() + encoded.getValue("tuneParams").jsonObject
        )
        return json.encodeToString(JsonObject(fields))
    }
}

object ColorSerializer : KSerializer<Color> {
    override val descriptor = PrimitiveSerialDescriptor("PackedColor", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Color) = encoder.encodeString(value.value.toString())

    override fun deserialize(decoder: Decoder): Color = Color(decoder.decodeString().toULong())
}

object SavedDeviceSerializer : KSerializer<SavedDevice> {
    override val descriptor = StoredDevice.serializer().descriptor

    override fun serialize(encoder: Encoder, value: SavedDevice) {
        StoredDevice.serializer().serialize(encoder, StoredDevice(
            value.id, value.displayName, value.bluetoothNames,
            StoredMedia(value.mediaType.name.lowercase(), value.mediaFile, value.originalFileName)
        ))
    }

    override fun deserialize(decoder: Decoder): SavedDevice {
        val value = StoredDevice.serializer().deserialize(decoder)
        return SavedDevice(
            value.id, value.displayName, value.bluetoothNames,
            DeviceMediaType.valueOf(value.media.type.uppercase()), value.media.file, value.media.originalFileName
        )
    }
}

@Serializable
private data class StoredDevice(
    val id: String,
    val displayName: String,
    val bluetoothNames: List<String>,
    val media: StoredMedia
)

@Serializable
private data class StoredMedia(val type: String, val file: String, val originalFileName: String)

package ru.artyom.thebudsapp.data

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConfigJsonTest {
    private val device = SavedDevice("buds", "My Buds", listOf("BT Buds"), DeviceMediaType.VIDEO,
        "device_media/1234.media", "buds.mp4")

    @Test
    fun roundTripPreservesAllTypedValuesAndLegacyFieldNames() {
        val original = AppConfig(devices = listOf(device),
            tuneParams = TuneConfig(false, Color(0x7F123456), 2, 72.5, 125.0))
        val document = AppConfigJson.encode(original)
        assertEquals(original, AppConfigJson.decode(document))

        val root = Json.parseToJsonElement(document).jsonObject
        val media = root.getValue("devices").jsonArray.single().jsonObject.getValue("media").jsonObject
        assertEquals("video", media.getValue("type").jsonPrimitive.content)
        assertEquals(device.mediaFile, media.getValue("file").jsonPrimitive.content)
        assertEquals("false", root.getValue("tuneParams").jsonObject.getValue("0").jsonPrimitive.content)
        assertFalse(root.getValue("tuneParams").jsonObject.containsKey("blurredBackground"))
    }

    @Test
    fun oldDeviceConfigLoadsWithDefaultSettings() {
        val document = """{"schemaVersion":1,"devices":[]}"""
        assertEquals(AppConfig(), AppConfigJson.decode(document))
    }

    @Test
    fun updatingSettingsPreservesUnknownFieldsAndUntouchedDeviceRecords() {
        val original = AppConfig(devices = listOf(device))
        val root = Json.parseToJsonElement(AppConfigJson.encode(original)).jsonObject
        val entry = root.getValue("devices").jsonArray.single().jsonObject
        val extended = JsonObject(root + mapOf(
            "extra" to JsonPrimitive("keep"),
            "devices" to kotlinx.serialization.json.JsonArray(listOf(JsonObject(entry + ("future" to JsonPrimitive(7)))))
        )).toString()
        val updated = original.copy(tuneParams = original.tuneParams.copy(blurredBackground = false))
        val result = Json.parseToJsonElement(AppConfigJson.encodeUpdate(extended, updated)).jsonObject
        assertEquals(JsonPrimitive("keep"), result["extra"])
        assertEquals(root.getValue("schemaVersion"), result["schemaVersion"])
        assertEquals(JsonPrimitive(7), result.getValue("devices").jsonArray.single().jsonObject["future"])
        assertEquals(updated, AppConfigJson.decode(result.toString()))
    }

    @Test
    fun invalidTypesAndUnknownVersionsAreRejected() {
        assertTrue(runCatching {
            AppConfigJson.decode("""{"schemaVersion":1,"devices":[],"tuneParams":{"0":"invalid"}}""")
        }.isFailure)
        assertTrue(runCatching {
            AppConfigJson.decode("""{"schemaVersion":2,"devices":[]}""")
        }.isFailure)
        assertTrue(runCatching { AppConfigJson.decode("""{"devices":[]}""") }.isFailure)
    }
}

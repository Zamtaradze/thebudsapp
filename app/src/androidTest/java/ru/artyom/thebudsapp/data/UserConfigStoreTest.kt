package ru.artyom.thebudsapp.data

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.UUID

class UserConfigStoreTest {
    private lateinit var directory: File
    private lateinit var context: Context
    private lateinit var store: UserConfigStore
    private val preferencesName = "config_test_${UUID.randomUUID()}"

    @Before
    fun setUp() = runBlocking {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        directory = File(target.cacheDir, preferencesName).apply { mkdirs() }
        context = object : ContextWrapper(target) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = directory
            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
                target.getSharedPreferences(preferencesName, mode)
        }
        store = UserConfigStore(context)
        store.read()
        Unit
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("device_catalog", Context.MODE_PRIVATE).edit().clear().commit()
        directory.deleteRecursively()
    }

    @Test
    fun concurrentClientUpdatesPreserveBothSectionsAndUnknownFields() = runBlocking {
        val file = configFile()
        file.writeText(JSONObject(file.readText()).put("extra", "preserve").toString())
        coroutineScope {
            repeat(20) { index ->
                launch {
                    val device = SavedDevice("id-$index", "Buds $index", listOf("BT $index"),
                        DeviceMediaType.IMAGE, "device_media/${UUID.randomUUID()}.media", "buds.png")
                    store.update { it.copy(devices = it.devices + device) }
                }
                launch {
                    store.update { it.copy(tuneParams = it.tuneParams.copy(scale = it.tuneParams.scale + 1)) }
                }
            }
        }
        val config = UserConfigStore(context).read()
        assertEquals(20, config.devices.size)
        assertEquals(21, config.tuneParams.scale)
        assertEquals("preserve", JSONObject(file.readText()).getString("extra"))
        assertEquals(config, store.state.value.config)
        assertEquals(1, directory.listFiles()!!.count { it.extension == "json" })
    }

    @Test
    fun failedClientUpdateDoesNotWritePartialChanges() = runBlocking {
        val file = configFile()
        val before = file.readText()
        val config = store.state.value.config
        assertTrue(runCatching {
            store.update { error("Client update failed") }
        }.isFailure)
        assertEquals(before, file.readText())
        assertEquals(config, store.state.value.config)
    }

    @Test
    fun corruptConfigIsNotOverwritten() = runBlocking {
        val file = configFile().apply { writeText("broken json") }
        assertTrue(runCatching {
            store.update { it.copy(tuneParams = it.tuneParams.copy(blurredBackground = false)) }
        }.isFailure)
        assertEquals("broken json", file.readText())
    }

    private fun configFile() = File(directory, "${store.userName}_config.json")
}

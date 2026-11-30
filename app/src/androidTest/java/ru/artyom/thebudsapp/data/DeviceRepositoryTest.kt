package ru.artyom.thebudsapp.data

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.UUID

class DeviceRepositoryTest {
    private lateinit var directory: File
    private lateinit var context: Context
    private lateinit var repository: DeviceRepository
    private lateinit var configStore: UserConfigStore
    private lateinit var source: File
    private val preferencesName = "catalog_test_${UUID.randomUUID()}"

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
        source = File(directory, "source.png")
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        configStore = UserConfigStore(context)
        repository = DeviceRepository(context, configStore)
        val state = repository.state.first { !it.loading }
        assertNull(state.error)
        assertTrue(state.userName.isNotBlank())
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("device_catalog", Context.MODE_PRIVATE).edit().clear().commit()
        directory.deleteRecursively()
    }

    @Test
    fun savedDeviceSurvivesReloadAndDeletionOfOriginalFile() = runBlocking {
        repository.saveDevice(null, "Мои наушники", listOf("Test Buds"), Uri.fromFile(source))
        val saved = repository.state.value.devices.single()
        assertTrue(catalogFile().isFile)
        assertTrue(repository.mediaFile(saved).isFile)
        source.delete()

        val restored = DeviceRepository(context, UserConfigStore(context))
        val state = restored.state.first { !it.loading }
        assertNull(state.error)
        assertEquals(repository.state.value.userName, state.userName)
        assertEquals(saved, state.devices.single())
        assertTrue(restored.mediaFile(saved).isFile)
    }

    @Test
    fun invalidReplacementPreservesCatalogAndPreviousMedia() = runBlocking {
        repository.saveDevice(null, "Мои наушники", listOf("Test Buds"), Uri.fromFile(source))
        val before = repository.state.value.devices.single()
        val catalog = catalogFile().readText()
        val invalid = File(directory, "invalid.txt").apply { writeText("not an image") }

        val result = runCatching {
            repository.saveDevice(before.id, "Изменено", before.bluetoothNames, Uri.fromFile(invalid))
        }
        assertTrue(result.isFailure)
        assertEquals(before, repository.state.value.devices.single())
        assertEquals(catalog, catalogFile().readText())
        assertTrue(repository.mediaFile(before).isFile)
        assertEquals(1, File(directory, "device_media").listFiles()!!.size)
    }

    @Test
    fun editingWithoutReplacementKeepsMediaAndPreservesExactBluetoothNames() = runBlocking {
        repository.saveDevice(null, "Мои наушники", listOf("Test Buds"), Uri.fromFile(source))
        val before = repository.state.value.devices.single()
        repository.saveDevice(before.id, "Новое название", listOf(" Test Buds "), null)
        repository.reload()
        val after = repository.state.value.devices.single()
        assertEquals(before.id, after.id)
        assertEquals(before.mediaFile, after.mediaFile)
        assertEquals(listOf(" Test Buds "), after.bluetoothNames)
        assertEquals("Новое название", after.displayName)
    }

    @Test
    fun legacyCatalogMigratesToAutomaticPrefixAndDeletionRemovesImportedMedia() = runBlocking {
        repository.saveDevice(null, "Мои наушники", listOf("Test Buds"), Uri.fromFile(source))
        configStore.update { it.copy(tuneParams = it.tuneParams.copy(blurredBackground = false)) }
        val saved = repository.state.value.devices.single()
        val legacyFile = File(directory, "Артём_config.json").apply { writeText(catalogFile().readText()) }
        catalogFile().delete()
        context.getSharedPreferences("device_catalog", Context.MODE_PRIVATE).edit()
            .remove("catalog_prefix").putString("user_name", "Артём").commit()

        val restored = DeviceRepository(context, UserConfigStore(context))
        val state = restored.state.first { !it.loading }
        assertNull(state.error)
        assertTrue(state.userName.isNotBlank())
        assertEquals(state.userName, context.getSharedPreferences("device_catalog", Context.MODE_PRIVATE)
            .getString("catalog_prefix", null))
        assertEquals(listOf(saved), state.devices)
        assertFalse(configStore.read().tuneParams.blurredBackground)
        assertTrue(File(directory, "${state.userName}_config.json").isFile)
        assertFalse(legacyFile.exists())
        restored.deleteDevice(saved.id)
        assertFalse(restored.mediaFile(saved).exists())
        restored.reload()
        assertTrue(restored.state.value.devices.isEmpty())
    }

    @Test
    fun corruptCatalogIsNotOverwrittenBySubsequentSaves() = runBlocking {
        val file = catalogFile().apply { writeText("broken json") }
        repository.reload()
        assertNotNull(repository.state.value.error)
        assertTrue(runCatching { repository.deleteDevice("missing") }.isFailure)
        assertTrue(runCatching { configStore.update { it.copy(tuneParams = it.tuneParams.copy(blurredBackground = false)) } }.isFailure)
        assertTrue(runCatching {
            repository.saveDevice(null, "Наушники", listOf("Test Buds"), Uri.fromFile(source))
        }.isFailure)
        assertEquals("broken json", file.readText())
    }

    @Test
    fun corruptLegacyCatalogIsPreservedDuringMigration() = runBlocking {
        catalogFile().delete()
        val legacyFile = File(directory, "Артём_config.json").apply { writeText("broken json") }
        val preferences = context.getSharedPreferences("device_catalog", Context.MODE_PRIVATE)
        preferences.edit().remove("catalog_prefix").putString("user_name", "Артём").commit()

        val restored = DeviceRepository(context, UserConfigStore(context))
        assertNotNull(restored.state.first { !it.loading }.error)
        assertEquals("broken json", legacyFile.readText())
        assertEquals("Артём", preferences.getString("user_name", null))
        assertNull(preferences.getString("catalog_prefix", null))
    }

    @Test
    fun tuningAndDeviceChangesPreserveEachOtherInSharedConfig() = runBlocking {
        repository.saveDevice(null, "Мои наушники", listOf("Test Buds"), Uri.fromFile(source))
        val saved = repository.state.value.devices.single()
        configStore.update { it.copy(tuneParams = it.tuneParams.copy(blurredBackground = false, scale = 2)) }
        repository.saveDevice(saved.id, "Новое название", saved.bluetoothNames, null)
        assertFalse(configStore.read().tuneParams.blurredBackground)

        coroutineScope {
            launch { configStore.update { it.copy(tuneParams = it.tuneParams.copy(blurredBackground = true, scale = 3)) } }
            launch { repository.saveDevice(saved.id, "Изменено", saved.bluetoothNames, null) }
        }

        val json = JSONObject(catalogFile().readText())
        assertEquals("Изменено", json.getJSONArray("devices").getJSONObject(0).getString("displayName"))
        assertTrue(json.getJSONObject("tuneParams").getBoolean("0"))
        assertEquals(3, json.getJSONObject("tuneParams").getInt("23"))

        repository.deleteDevice(saved.id)
        repository.reload()
        assertTrue(repository.state.value.devices.isEmpty())
        assertTrue(configStore.read().tuneParams.blurredBackground)
        assertEquals(3, configStore.read().tuneParams.scale)
    }

    private fun catalogFile(): File = File(directory, "${repository.state.value.userName}_config.json")
}

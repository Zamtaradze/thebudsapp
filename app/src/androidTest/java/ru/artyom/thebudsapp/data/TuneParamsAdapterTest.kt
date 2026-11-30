package ru.artyom.thebudsapp.data

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.UUID

class TuneParamsAdapterTest {
    private lateinit var directory: File
    private lateinit var context: Context
    private lateinit var store: UserConfigStore
    private lateinit var adapter: TuneParamsAdapter
    private val pending = mutableListOf<Job>()
    private val preferencesName = "tuning_test_${UUID.randomUUID()}"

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
        adapter = TuneParamsAdapter(object : State<UserConfigState> {
            override val value get() = store.state.value
        }) { pending += store.updateAsync(it) }
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("device_catalog", Context.MODE_PRIVATE).edit().clear().commit()
        directory.deleteRecursively()
    }

    @Test
    fun assignmentsPersistAllSettingsAndSurviveRestart() = runBlocking {
        adapter.blurredBackground.value = false
        adapter.color.value = Color(0x7F123456)
        adapter.scale.value = 2
        adapter.opacity.value = 72.5
        adapter.animationSpeed.value = 125.0
        pending.forEach { it.join() }

        val expected = TuneConfig(false, Color(0x7F123456), 2, 72.5, 125.0)
        assertEquals(expected, UserConfigStore(context).read().tuneParams)
        assertEquals(false, adapter.blurredBackground.value)
        assertEquals(2, adapter.scale.value)
        assertEquals(1, directory.listFiles()!!.count { it.extension == "json" })
    }

    @Test
    fun submittedPropertyChangePreservesConcurrentDeviceUpdate() = runBlocking {
        val device = SavedDevice("buds", "My Buds", listOf("BT Buds"), DeviceMediaType.IMAGE,
            "device_media/${UUID.randomUUID()}.media", "buds.png")
        adapter.blurredBackground.value = false
        store.update { it.copy(devices = it.devices + device) }
        pending.forEach { it.join() }

        val config = UserConfigStore(context).read()
        assertEquals(listOf(device), config.devices)
        assertEquals(false, config.tuneParams.blurredBackground)
    }

    @Test
    fun rapidAssignmentsPreserveSubmissionOrder() = runBlocking {
        repeat(50) { adapter.scale.value = it + 1 }
        pending.forEach { it.join() }
        assertEquals(50, UserConfigStore(context).read().tuneParams.scale)
    }

    @Test
    fun readingBoundPropertyDoesNotTriggerSaving() {
        val file = File(directory, "${store.userName}_config.json")
        val before = file.readText()
        assertEquals(true, adapter.blurredBackground.value)
        assertEquals(before, file.readText())
        assertEquals(0, pending.size)
    }

    @Test
    fun asynchronousSaveFailureIsReportedAndPreservesPreviousState() = runBlocking {
        val file = File(directory, "${store.userName}_config.json").apply { writeText("broken json") }
        adapter.blurredBackground.value = false
        pending.forEach { it.join() }

        assertNotNull(store.state.value.error)
        assertEquals(true, adapter.blurredBackground.value)
        assertEquals("broken json", file.readText())
    }
}

package ru.artyom.thebudsapp.data

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SavedDeviceTest {
    private val saved = SavedDevice("id", "Наушники", listOf("My Buds"), DeviceMediaType.IMAGE, "device_media/a.media", "a.png")

    @Test
    fun builtInNamesCannotBeOverridden() {
        assertNotNull(validateDeviceNames("Свои", listOf("Built-in"), emptyList(), setOf("Built-in")))
    }

    @Test
    fun anotherUserDeviceCannotClaimAnExistingName() {
        assertNotNull(validateDeviceNames("Свои", listOf("My Buds"), listOf(saved), emptySet()))
    }

    @Test
    fun editingKeepsOwnNamesAndMatchingRemainsExact() {
        assertNull(validateDeviceNames("Новое название", listOf("My Buds"), listOf(saved), emptySet(), "id"))
        assertNull(validateDeviceNames("Другая модель", listOf("My Buds Pro"), listOf(saved), emptySet()))
        assertNull(validateDeviceNames("Другой регистр", listOf("my buds"), listOf(saved), emptySet()))
    }

    @Test
    fun blankAndDuplicateNamesAreRejected() {
        assertNotNull(validateDeviceNames("", listOf("Buds"), emptyList(), emptySet()))
        assertNotNull(validateDeviceNames("Свои", emptyList(), emptyList(), emptySet()))
        assertNotNull(validateDeviceNames("Свои", listOf(" "), emptyList(), emptySet()))
        assertNotNull(validateDeviceNames("Свои", listOf("Buds", "Buds"), emptyList(), emptySet()))
    }

    @Test
    fun userNamesSupportCyrillicButCannotEscapeTheCatalogDirectory() {
        assertNull(validateCatalogUserName("Артём_123"))
        assertNotNull(validateCatalogUserName("../user"))
        assertNotNull(validateCatalogUserName("user/name"))
        assertNotNull(validateCatalogUserName(""))
        assertNotNull(validateCatalogUserName("a".repeat(65)))
    }
}

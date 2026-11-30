package net.moonbaseone.vera.shared.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeControllerTest {
    @Test
    fun select_persistsChoice() {
        val store = InMemoryThemePreferenceStore()
        val controller = ThemeController(store)
        controller.bootstrap()
        assertEquals(ThemeChoice.System, controller.choice.value)

        controller.select(ThemeChoice.Dark)
        assertEquals(ThemeChoice.Dark, controller.choice.value)
        assertEquals(ThemeChoice.Dark, store.read())
    }
}

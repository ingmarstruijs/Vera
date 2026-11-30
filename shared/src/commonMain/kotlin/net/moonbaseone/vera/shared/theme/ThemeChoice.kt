package net.moonbaseone.vera.shared.theme

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How Vera picks light or dark colors. */
enum class ThemeChoice {
    System,
    Light,
    Dark,
    ;

    companion object {
        fun fromStored(value: String?): ThemeChoice =
            entries.firstOrNull { it.name == value } ?: System
    }
}

interface ThemePreferenceStore {
    fun read(): ThemeChoice
    fun write(choice: ThemeChoice)
}

class InMemoryThemePreferenceStore : ThemePreferenceStore {
    private var stored: ThemeChoice = ThemeChoice.System

    override fun read(): ThemeChoice = stored

    override fun write(choice: ThemeChoice) {
        stored = choice
    }
}

/** Remembers the appearance choice and exposes it to the UI. */
class ThemeController(
    private val preferenceStore: ThemePreferenceStore,
) {
    private val _choice = MutableStateFlow(ThemeChoice.System)
    val choice: StateFlow<ThemeChoice> = _choice.asStateFlow()

    fun bootstrap() {
        _choice.value = preferenceStore.read()
    }

    fun select(choice: ThemeChoice) {
        if (choice == _choice.value) return
        _choice.value = choice
        preferenceStore.write(choice)
    }
}

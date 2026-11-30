package net.moonbaseone.vera.shared.theme

import android.content.Context

class AndroidThemePreferenceStore(
    context: Context,
    prefsName: String = "vera_theme_prefs",
) : ThemePreferenceStore {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun read(): ThemeChoice = ThemeChoice.fromStored(prefs.getString(KEY, null))

    override fun write(choice: ThemeChoice) {
        prefs.edit().putString(KEY, choice.name).apply()
    }

    private companion object {
        const val KEY = "theme_choice"
    }
}

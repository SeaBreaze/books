package app.homelibrary.ui.theme

import android.content.Context

class ThemeStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("theme", Context.MODE_PRIVATE)

    /** Читает, включена ли тёмная тема. */
    fun isDark(): Boolean = prefs.getBoolean(KEY_DARK, false)

    /** Сохраняет выбор светлой или тёмной темы. */
    fun setDark(dark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK, dark).apply()
    }

    companion object {
        private const val KEY_DARK = "dark"
    }
}

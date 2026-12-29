package com.atharva.launcher.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Accent(val label: String, val color: Color) {
    Violet("Violet", Color(0xFF8B5CF6)),
    Cyan("Cyan", Color(0xFF06B6D4)),
    Pink("Pink", Color(0xFFEC4899)),
    Amber("Amber", Color(0xFFF59E0B)),
    Green("Green", Color(0xFF10B981)),
    Mono("Mono", Color(0xFFE4E4E7))
}

data class LauncherPrefs(
    val favorites: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val accent: Accent = Accent.Violet,
    val gridCols: Int = 4,
    val iconScale: Float = 1.0f,
    val showClockSeconds: Boolean = false,
    val showDock: Boolean = true,
    val gestureNotif: Boolean = true,
    val gestureDrawer: Boolean = true,
    val doubleTapLock: Boolean = false,
    val defaultFavoritesSeeded: Boolean = false
)

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("atharva_launcher", Context.MODE_PRIVATE)

    private val _prefs = MutableStateFlow(load())
    val prefsFlow: StateFlow<LauncherPrefs> = _prefs

    private fun load(): LauncherPrefs {
        val favs = prefs.getStringSet("favorites", emptySet())?.toList() ?: emptyList()
        val hidden = prefs.getStringSet("hidden", emptySet()) ?: emptySet()
        val accentName = prefs.getString("accent", Accent.Violet.name) ?: Accent.Violet.name
        val accent = Accent.entries.firstOrNull { it.name == accentName } ?: Accent.Violet
        return LauncherPrefs(
            favorites = favs,
            hidden = hidden,
            accent = accent,
            gridCols = prefs.getInt("gridCols", 4).coerceIn(3, 6),
            iconScale = prefs.getFloat("iconScale", 1.0f),
            showClockSeconds = prefs.getBoolean("showClockSeconds", false),
            showDock = prefs.getBoolean("showDock", true),
            gestureNotif = prefs.getBoolean("gestureNotif", true),
            gestureDrawer = prefs.getBoolean("gestureDrawer", true),
            doubleTapLock = prefs.getBoolean("doubleTapLock", false),
            defaultFavoritesSeeded = prefs.getBoolean("seeded", false)
        )
    }

    private fun save(p: LauncherPrefs) {
        prefs.edit()
            .putStringSet("favorites", p.favorites.toSet())
            .putStringSet("hidden", p.hidden)
            .putString("accent", p.accent.name)
            .putInt("gridCols", p.gridCols)
            .putFloat("iconScale", p.iconScale)
            .putBoolean("showClockSeconds", p.showClockSeconds)
            .putBoolean("showDock", p.showDock)
            .putBoolean("gestureNotif", p.gestureNotif)
            .putBoolean("gestureDrawer", p.gestureDrawer)
            .putBoolean("doubleTapLock", p.doubleTapLock)
            .putBoolean("seeded", p.defaultFavoritesSeeded)
            .apply()
        _prefs.value = p
    }

    fun setFavorites(list: List<String>) =
        save(_prefs.value.copy(favorites = list, defaultFavoritesSeeded = true))

    fun toggleFavorite(key: String) {
        val cur = _prefs.value.favorites.toMutableList()
        if (cur.contains(key)) cur.remove(key) else cur.add(key)
        setFavorites(cur)
    }

    fun moveFavorite(from: Int, to: Int) {
        val cur = _prefs.value.favorites.toMutableList()
        if (from !in cur.indices || to !in cur.indices) return
        val item = cur.removeAt(from)
        cur.add(to, item)
        setFavorites(cur)
    }

    fun setHidden(key: String, hidden: Boolean) {
        val cur = _prefs.value.hidden.toMutableSet()
        if (hidden) cur.add(key) else cur.remove(key)
        save(_prefs.value.copy(hidden = cur))
    }

    fun update(transform: (LauncherPrefs) -> LauncherPrefs) {
        save(transform(_prefs.value))
    }
}

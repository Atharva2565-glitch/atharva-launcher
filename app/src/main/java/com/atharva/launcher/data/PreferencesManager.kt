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
    val defaultFavoritesSeeded: Boolean = false,
    val smartDock: Boolean = true,
    val gradientClock: Boolean = true,
    val clockStyle: String = "clean",
    val iconShape: String = "rounded",
    val focusMinutes: Int = 0,
    val focusAllowed: Set<String> = emptySet(),
    val lastUsed: Map<String, Long> = emptyMap(),
    val recentApps: List<String> = emptyList(),
    val waveMode: Boolean = true,
    val waveFolders: List<String> = emptyList()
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
            defaultFavoritesSeeded = prefs.getBoolean("seeded", false),
            smartDock = prefs.getBoolean("smartDock", true),
            gradientClock = prefs.getBoolean("gradientClock", true),
            clockStyle = prefs.getString("clockStyle", "gravity") ?: "gravity",
            iconShape = prefs.getString("iconShape", "rounded") ?: "rounded",
            focusMinutes = prefs.getInt("focusMinutes", 0),
            focusAllowed = prefs.getStringSet("focusAllowed", emptySet()) ?: emptySet(),
            lastUsed = parseLastUsed(prefs.getString("lastUsed", "") ?: ""),
            recentApps = (prefs.getString("recentApps", "") ?: "").split(",").filter { it.isNotBlank() },
            waveMode = prefs.getBoolean("waveMode", true),
            waveFolders = deriveWaveFolders(prefs)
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
            .putBoolean("smartDock", p.smartDock)
            .putBoolean("gradientClock", p.gradientClock)
            .putString("clockStyle", p.clockStyle)
            .putString("iconShape", p.iconShape)
            .putInt("focusMinutes", p.focusMinutes)
            .putStringSet("focusAllowed", p.focusAllowed)
            .putString("lastUsed", p.lastUsed.entries.joinToString(",") { "${it.key}=${it.value}" })
            .putString("recentApps", p.recentApps.joinToString(","))
            .putBoolean("waveMode", p.waveMode)
            .apply()
        _prefs.value = p
    }

    private fun deriveWaveFolders(p: SharedPreferences): List<String> {
        // Derive wave folders from favorites: favorites minus seeded defaults are
        // treated as user folders. Stored as pkg keys for stability.
        val favs = p.getStringSet("favorites", emptySet()) ?: emptySet()
        val defaults = setOf(
            "com.android.settings", "com.google.android.apps.messaging",
            "com.android.chrome", "com.google.android.youtube", "com.whatsapp",
            "com.google.android.gm", "com.android.camera2", "com.google.android.apps.photos"
        )
        return favs.filter { key -> defaults.none { key.startsWith(it) } }
    }

    private fun parseLastUsed(raw: String): Map<String, Long> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(",").mapNotNull { part ->
            val kv = part.split("=")
            if (kv.size == 2) kv[0] to (kv[1].toLongOrNull() ?: 0L) else null
        }.toMap()
    }

    fun recordLaunch(key: String) {
        val p = _prefs.value
        val newLast = p.lastUsed + (key to System.currentTimeMillis())
        val newRecent = (listOf(key) + p.recentApps.filter { it != key }).take(6)
        save(p.copy(lastUsed = newLast, recentApps = newRecent))
    }

    fun setFocus(allowed: Set<String>, minutes: Int) {
        save(_prefs.value.copy(focusAllowed = allowed, focusMinutes = minutes))
    }

    fun clearFocus() {
        save(_prefs.value.copy(focusAllowed = emptySet(), focusMinutes = 0))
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

package com.atharva.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atharva.launcher.data.AppRepository
import com.atharva.launcher.data.InstalledApp
import com.atharva.launcher.data.LauncherActions
import com.atharva.launcher.data.PreferencesManager
import com.atharva.launcher.ui.drawer.DrawerScreen
import com.atharva.launcher.ui.home.HomeScreen
import com.atharva.launcher.ui.settings.SettingsScreen
import com.atharva.launcher.ui.theme.AtharvaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = AppRepository(applicationContext)
        val prefsManager = PreferencesManager(applicationContext)
        setContent {
            val prefs by prefsManager.prefsFlow.collectAsState()
            AtharvaTheme(accent = prefs.accent) {
                LauncherRoot(repo, prefsManager, prefs)
            }
        }
    }
}

private enum class RootPage { Home, Drawer, Settings }

@Composable
private fun LauncherRoot(
    repo: AppRepository,
    prefsManager: PreferencesManager,
    prefs: com.atharva.launcher.data.LauncherPrefs
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var page by remember { mutableStateOf(RootPage.Home) }
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var showLockInfo by remember { mutableStateOf(false) }
    var firstLaunchPromptShown by remember { mutableStateOf(false) }
    var focusEndsAt by remember { mutableStateOf(0L) }
    var nowTick by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowTick = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }
    LaunchedEffect(prefs.focusAllowed.isNotEmpty(), prefs.focusMinutes) {
        focusEndsAt = if (prefs.focusAllowed.isNotEmpty() && prefs.focusMinutes > 0) {
            System.currentTimeMillis() + prefs.focusMinutes * 60_000L
        } else 0L
    }
    val focusActive = prefs.focusAllowed.isNotEmpty() && focusEndsAt > nowTick
    val focusLeftMin = if (focusActive) ((focusEndsAt - nowTick + 59_999) / 60_000).toInt() else 0
    val focusLabel = if (focusActive) "Only ${prefs.focusAllowed.size} app(s) allowed — tap End to stop" else ""

    LaunchedEffect(Unit) {
        val loaded = repo.loadLaunchableApps()
        apps = loaded
        loading = false
        // Seed sensible favorites on very first run so home isn't empty.
        if (!prefs.defaultFavoritesSeeded && loaded.isNotEmpty()) {
            val preferredPkgs = listOf(
                "com.android.settings",
                "com.google.android.apps.messaging",
                "com.android.chrome",
                "com.google.android.youtube",
                "com.whatsapp",
                "com.google.android.gm",
                "com.android.camera2",
                "com.google.android.apps.photos"
            )
            val seeds = preferredPkgs.mapNotNull { pkg ->
                loaded.firstOrNull { it.packageName == pkg }?.key
            }.take(8)
            val fallback = loaded.take(4).map { it.key }
            prefsManager.setFavorites(if (seeds.isNotEmpty()) seeds else fallback)
        }
    }

    LaunchedEffect(prefs) {
        // If user picks our app as default home later, don't nag again.
        if (!firstLaunchPromptShown && apps.isNotEmpty()) {
            firstLaunchPromptShown = true
        }
    }

    val visibleApps = remember(apps, prefs.hidden, query, prefs.recentApps) {
        val q = query.trim().lowercase()
        val base = if (focusActive) {
            apps.filter { prefs.focusAllowed.contains(it.key) }
        } else {
            apps.filter { !prefs.hidden.contains(it.key) }
        }
        val filtered = base.filter { app ->
            q.isBlank() || app.label.lowercase().contains(q) || app.packageName.lowercase().contains(q)
        }
        if (q.isBlank() && !focusActive) {
            val byKey = base.associateBy { it.key }
            val recent = prefs.recentApps.mapNotNull { byKey[it] }
            val rest = filtered.filter { it.key !in prefs.recentApps }
            recent + rest
        } else filtered
    }

    BackHandler(enabled = page != RootPage.Home) {
        page = RootPage.Home
        query = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF07070B), Color(0xFF0B0B16), Color(0xFF07070B))
                )
            )
    ) {
        when (page) {
            RootPage.Home -> HomeScreen(
                apps = if (focusActive) apps.filter { prefs.focusAllowed.contains(it.key) } else apps,
                prefs = prefs,
                repository = repo,
                accent = prefs.accent,
                onOpenDrawer = { page = RootPage.Drawer },
                onOpenSettings = { page = RootPage.Settings },
                onToggleFavorite = { prefsManager.toggleFavorite(it.key) },
                onHideApp = { prefsManager.setHidden(it.key, true) },
                onOpenNotifications = { LauncherActions.expandNotifications(context) },
                onExpandNotifications = { LauncherActions.expandNotifications(context) },
                onDoubleTap = {
                    if (!LauncherActions.lockScreen(context)) showLockInfo = true
                },
                onSearchTap = { page = RootPage.Drawer },
                onSearchText = { query = it },
                searchQuery = query,
                onLaunchRecord = { key -> prefsManager.recordLaunch(key) },
                focusInfo = if (focusActive) focusLeftMin to focusLabel else null,
                onEndFocus = { prefsManager.clearFocus() }
            )
            RootPage.Drawer -> DrawerScreen(
                visibleApps = visibleApps,
                allAppsCount = apps.size,
                prefs = prefs,
                repository = repo,
                accent = prefs.accent,
                query = query,
                onQueryChange = { query = it },
                onToggleFavorite = { prefsManager.toggleFavorite(it.key) },
                onHideApp = { prefsManager.setHidden(it.key, true) },
                onUnhideApp = { prefsManager.setHidden(it.key, false) },
                onLaunchRecord = { key -> prefsManager.recordLaunch(key) },
                onClose = { page = RootPage.Home; query = "" }
            )
            RootPage.Settings -> SettingsScreen(
                prefs = prefs,
                allApps = apps,
                repository = repo,
                onBack = { page = RootPage.Home },
                onUpdate = { transform -> prefsManager.update(transform) },
                onUnhide = { prefsManager.setHidden(it.key, false) },
                onResetHome = { page = RootPage.Home; query = "" },
                onOpenDefaultHome = {
                    scope.launch(Dispatchers.Main) {
                        val started = LauncherActions.requestHomeRole(context)
                        if (!started) LauncherActions.openDefaultHomeSettings(context)
                    }
                },
                onOpenLockInfo = { showLockInfo = true },
                onStartFocus = { allowed, minutes -> prefsManager.setFocus(allowed, minutes) },
                onEndFocus = { prefsManager.clearFocus() }
            )
        }

        if (loading) {
            Surface(color = Color(0xFF0B0B12), modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text("Loading apps…", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showLockInfo) {
        Dialog(onDismissRequest = { showLockInfo = false }) {
            Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = Color(0xFF15151F)) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text("Lock screen permission", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Android only allows double-tap lock with a Device Admin grant. " +
                            "If not granted, double-tap does nothing (safe by design). " +
                            "Grant it in Settings → Security → Device admin apps → AtharvaLauncher if you want it.",
                        color = Color(0xFFD4D4D8),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                    Button(
                        onClick = { showLockInfo = false },
                        colors = ButtonDefaults.buttonColors(containerColor = prefs.accent.color),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Got it", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


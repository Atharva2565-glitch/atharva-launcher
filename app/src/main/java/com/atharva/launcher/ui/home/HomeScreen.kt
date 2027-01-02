package com.atharva.launcher.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atharva.launcher.data.Accent
import com.atharva.launcher.data.InstalledApp
import com.atharva.launcher.data.LauncherPrefs
import com.atharva.launcher.ui.AppIconView
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Packages suggested by time-of-day bucket (smart dock suggestions). */
private val SUGGESTIONS: Map<IntRange, List<String>> = mapOf(
    5..8 to listOf(
        "com.google.android.calendar", "com.google.android.gm",
        "com.android.chrome", "com.google.android.apps.maps"
    ),
    9..16 to listOf(
        "com.google.android.gm", "com.whatsapp",
        "com.google.android.apps.messaging", "com.google.android.apps.maps"
    ),
    17..21 to listOf(
        "com.google.android.youtube", "com.google.android.apps.photos",
        "com.google.android.music", "com.spotify.music"
    ),
    22..23 to listOf(
        "com.google.android.apps.clock", "com.google.android.apps.photos",
        "com.android.settings", "com.google.android.youtube"
    ),
    0..4 to listOf("com.google.android.apps.clock", "com.android.settings")
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    apps: List<InstalledApp>,
    prefs: LauncherPrefs,
    repository: com.atharva.launcher.data.AppRepository,
    accent: Accent,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFavorite: (InstalledApp) -> Unit,
    onHideApp: (InstalledApp) -> Unit,
    onOpenNotifications: () -> Unit,
    onExpandNotifications: () -> Unit,
    onDoubleTap: () -> Unit,
    onSearchTap: () -> Unit,
    onSearchText: (String) -> Unit,
    searchQuery: String,
    onLaunchRecord: (String) -> Unit,
    focusInfo: Pair<Int, String>? = null,
    onEndFocus: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val favorites = prefs.favorites.mapNotNull { byKey[it] }

    // Smart dock: time-of-day suggestions first, then favorites tail.
    val suggested = SUGGESTIONS.entries.firstOrNull { (range, _) -> prefsFocusHour() in range }
        ?.value ?: emptyList()
    val suggestedApps = if (prefs.smartDock) {
        suggested.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
    } else emptyList()
    val dockApps = (suggestedApps + favorites.takeLast(4)).distinctBy { it.key }.take(4)

    var menuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var dragAccumX by remember { mutableStateOf(0f) }
    var dragAccumY by remember { mutableStateOf(0f) }
    var dragFired by remember { mutableStateOf(false) }
    var zoneTick by remember { mutableStateOf(0L) }

    fun buzz() {
        try { haptics.performHapticFeedback(HapticFeedbackType.LongPress) } catch (e: Exception) { /* ignore */ }
    }
    fun launch(app: InstalledApp) {
        buzz()
        onLaunchRecord(app.key)
        repository.launch(app)
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000)
        }
    }

    val showSeconds = prefs.showClockSeconds
    val timeFormat = remember(showSeconds) {
        SimpleDateFormat(if (showSeconds) "h:mm:ss" else "h:mm", Locale.getDefault())
    }
    val amPmFormat = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()) }
    val now = Date(nowMs)
    val timeText = timeFormat.format(now)
    val amPm = amPmFormat.format(now)
    val dateText = dateFormat.format(now)
    val calendar = Calendar.getInstance().apply { timeInMillis = nowMs }
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Good night"
    }
    val serifClock = prefs.clockStyle == "serif"

    // Animated gradient brush for the clock (violet -> pink -> cyan shift).
    val transition = rememberInfiniteTransition(label = "clockGradient")
    val anim by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse),
        label = "clockShift"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { if (prefs.doubleTapLock) onDoubleTap() })
            }
            .pointerInput(prefs.gestureDrawer, prefs.gestureNotif) {
                detectDragGestures(
                    onDragStart = { dragAccumX = 0f; dragAccumY = 0f; dragFired = false },
                    onDragEnd = { dragAccumX = 0f; dragAccumY = 0f; dragFired = false },
                    onDragCancel = { dragAccumX = 0f; dragAccumY = 0f; dragFired = false }
                ) { change, drag ->
                    change.consume()
                    dragAccumX += drag.x
                    dragAccumY += drag.y
                    if (dragFired) return@detectDragGestures
                    when {
                        prefs.gestureDrawer && dragAccumY < -90f -> { dragFired = true; buzz(); onOpenDrawer() }
                        prefs.gestureNotif && dragAccumY > 110f -> { dragFired = true; buzz(); onExpandNotifications() }
                        dragAccumX > 220f -> { dragFired = true; buzz(); onOpenNotifications() }
                        dragAccumX < -220f -> { dragFired = true; buzz(); onOpenSettings() }
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(26.dp))

            // Top row: greeting left, focus/settings affordances right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = greeting,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (focusInfo != null) {
                    Surface(shape = RoundedCornerShape(999.dp), color = accent.color) {
                        Text(
                            text = "◎ Focus ${focusInfo.first}m",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { buzz(); onEndFocus() }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                } else {
                    TextButton(onClick = { buzz(); onOpenSettings() }) {
                        Text("⚙", color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // --- Signature clock block ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (serifClock) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeText,
                            style = TextStyle(
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                                fontWeight = FontWeight.Light,
                                fontSize = 84.sp,
                                letterSpacing = 1.sp,
                                color = Color.White,
                                shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 6f), 18f)
                            ),
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.padding(bottom = 16.dp)) {
                            Text(amPm, color = accent.color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (prefs.gradientClock) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeText,
                            style = TextStyle(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFA78BFA),
                                        Color(0xFFE879F9),
                                        Color(0xFF22D3EE)
                                    ),
                                    startX = -60f + anim * 220f,
                                    endX = 260f + anim * 220f
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 76.sp,
                                shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 6f), 16f)
                            ),
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = amPm,
                            color = Color(0xFF22D3EE),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeText,
                            color = Color.White,
                            fontSize = 76.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = amPm,
                            color = accent.color,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                }
                Text(
                    text = dateText.uppercase(Locale.getDefault()),
                    color = Color(0xFFD4D4D8),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp
                )
            }

            Spacer(Modifier.height(20.dp))

            // Search pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.10f),
                modifier = Modifier.fillMaxWidth().clickable { buzz(); onSearchTap() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "⌕", color = accent.color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = if (searchQuery.isBlank()) "Search apps, actions…" else searchQuery,
                        color = if (searchQuery.isBlank()) Color(0xFFA1A1AA) else Color.White,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotBlank()) {
                        Text(
                            text = "✕",
                            color = Color(0xFFD4D4D8),
                            modifier = Modifier.clickable { onSearchText("") }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Focus banner
            if (focusInfo != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accent.color.copy(alpha = 0.18f),
                    modifier = Modifier.fillMaxWidth().border(1.dp, accent.color, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("◎", color = accent.color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.size(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Focus mode: ${focusInfo.first} min left", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(focusInfo.second, color = Color(0xFFD4D4D8), fontSize = 13.sp)
                        }
                        TextButton(onClick = { buzz(); onEndFocus() }) {
                            Text("End", color = accent.color, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            if (prefs.waveMode && prefs.clockStyle == "gravity") {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val gravityApps = remember(apps, favorites) {
                        val pool = (favorites + apps.sortedByDescending { prefs.lastUsed[it.key] ?: 0L })
                            .distinctBy { it.key }
                        pool.take(36)
                    }
                    GravityPlayHome(
                        apps = gravityApps,
                        repository = repository,
                        onLaunchRecord = onLaunchRecord,
                        onLongPressApp = { menuApp = it }
                    )
                    Text(
                        text = "Flick the icons. Tap to open.",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                    )
                }
            } else if (prefs.waveMode) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    WaveList(
                        apps = apps,
                        prefs = prefs,
                        repository = repository,
                        accent = accent,
                        onLaunchRecord = onLaunchRecord,
                        onLongPress = { menuApp = it }
                    )
                }
            } else if (favorites.isEmpty()) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No favorites yet", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Swipe up, long-press any app, tap “Add to favorites”.",
                        color = Color(0xFFA1A1AA), fontSize = 14.sp, textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { buzz(); onOpenDrawer() }) {
                        Text("Open app drawer", color = accent.color, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                val cols = prefs.gridCols.coerceIn(3, 6)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(favorites, key = { it.key }) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.combinedClickable(
                                onClick = { launch(app) },
                                onLongClick = { buzz(); menuApp = app }
                            )
                        ) {
                            launcherIcon(app, repository, (56 * prefs.iconScale).dp, prefs.iconShape)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Smart dock
            if (prefs.showDock && dockApps.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color.Black.copy(alpha = 0.34f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            dockApps.forEach { app ->
                                Box(
                                    modifier = Modifier.combinedClickable(
                                        onClick = { launch(app) },
                                        onLongClick = { buzz(); menuApp = app }
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    launcherIcon(app, repository, (52 * prefs.iconScale).dp, prefs.iconShape)
                                }
                            }
                        }
                        if (prefs.smartDock) {
                            Text(
                                text = "Suggested for this time",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 11.sp,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { buzz(); onOpenSettings() }) {
                    Text("⚙ Settings", color = Color(0xFFD4D4D8), fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = { buzz(); onOpenDrawer() }) {
                    Text("All apps ↑", color = accent.color, fontWeight = FontWeight.Bold)
                }
            }

            // Wave actions bar (unique): notifications / drawer / settings in thumb zone
            if (prefs.waveMode || prefs.clockStyle == "gravity") {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔔", fontSize = 19.sp, modifier = Modifier.clickable { buzz(); onOpenNotifications() })
                        Text("☰ Apps", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                            modifier = Modifier.clickable { buzz(); onOpenDrawer() })
                        Text("⌕", color = accent.color, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { buzz(); onSearchTap() })
                        Text("⚙", fontSize = 18.sp, modifier = Modifier.clickable { buzz(); onOpenSettings() })
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // Edge gesture hints (unique, discoverable)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("← edge: Settings", color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp)
                Text("Swipe ↑ drawer · ↓ notifications · → edge: Notifications", color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp)
            }
            Spacer(Modifier.height(6.dp))
        }

        // Edge zones (visual affordance corners)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(14.dp)
                .fillMaxHeight(0.5f)
                .background(Brush.horizontalGradient(listOf(accent.color.copy(alpha = 0.35f), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(14.dp)
                .fillMaxHeight(0.5f)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, accent.color.copy(alpha = 0.35f))))
        )

        menuApp?.let { app ->
            val shortcuts = remember(app.key) { repository.shortcutsFor(app) }
            ModalBottomSheet(onDismissRequest = { menuApp = null }) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        launcherIcon(app, repository, 52.dp, prefs.iconShape)
                        Spacer(Modifier.size(14.dp))
                        Column {
                            Text(app.label, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = Color(0xFFA1A1AA))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    shortcuts.forEach { sc ->
                        TextButton(
                            onClick = { repository.launchShortcut(sc); onLaunchRecord(app.key); menuApp = null },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("⚡ ${sc.label}", color = Color.White)
                        }
                    }
                    if (shortcuts.isNotEmpty()) {
                        androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(Modifier.height(6.dp))
                    }
                    TextButton(onClick = { launch(app); menuApp = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("Open app", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { onToggleFavorite(app); menuApp = null }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (prefs.favorites.contains(app.key)) "★ Remove from favorites" else "☆ Add to favorites", color = Color.White)
                    }
                    TextButton(onClick = { repository.appInfo(app); menuApp = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("App info", color = Color.White)
                    }
                    TextButton(onClick = { onHideApp(app); menuApp = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("Hide from drawer", color = Color(0xFFFCA5A5))
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

private fun prefsFocusHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

@Composable
private fun launcherIcon(
    app: InstalledApp,
    repository: com.atharva.launcher.data.AppRepository,
    size: Dp,
    shape: String
) {
    AppIconView(app, repository, size = size, shapeName = shape)
}

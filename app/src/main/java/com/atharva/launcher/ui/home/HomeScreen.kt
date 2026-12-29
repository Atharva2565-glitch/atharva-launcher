package com.atharva.launcher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    onExpandNotifications: () -> Unit,
    onDoubleTap: () -> Unit,
    onSearchTap: () -> Unit,
    onSearchText: (String) -> Unit,
    searchQuery: String
) {
    val context = LocalContext.current
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val favorites = prefs.favorites.mapNotNull { byKey[it] }
    val dockApps = favorites.takeLast(4)

    var menuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var dragAccum by remember { mutableStateOf(0f) }
    var dragFired by remember { mutableStateOf(false) }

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
    val hour = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Good night"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { if (prefs.doubleTapLock) onDoubleTap() },
                    onTap = { /* consumed only for double-tap handling */ }
                )
            }
            .pointerInput(prefs.gestureDrawer, prefs.gestureNotif) {
                detectDragGestures(
                    onDragStart = { dragAccum = 0f; dragFired = false },
                    onDragEnd = { dragAccum = 0f; dragFired = false },
                    onDragCancel = { dragAccum = 0f; dragFired = false }
                ) { change, drag ->
                    change.consume()
                    dragAccum += drag.y
                    if (!dragFired && prefs.gestureDrawer && dragAccum < -90f) {
                        dragFired = true
                        onOpenDrawer()
                    } else if (!dragFired && prefs.gestureNotif && dragAccum > 110f) {
                        dragFired = true
                        onExpandNotifications()
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(28.dp))

            // Clock block
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        color = Color.White,
                        fontSize = 72.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = amPm,
                        color = accent.color,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                Text(
                    text = dateText,
                    color = Color(0xFFD4D4D8),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = greeting,
                    color = Color(0xFFA1A1AA),
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(22.dp))

            // Search pill (opens drawer focused; typing filters there)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.10f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSearchTap() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "🔍", fontSize = 16.sp)
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = if (searchQuery.isBlank()) "Search apps…" else searchQuery,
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

            Spacer(Modifier.height(18.dp))

            if (favorites.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No favorites yet",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Swipe up, long-press any app, and tap “Add to favorites”.",
                        color = Color(0xFFA1A1AA),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onOpenDrawer) {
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
                                onClick = { repository.launch(app) },
                                onLongClick = { menuApp = app }
                            )
                        ) {
                            AppIconView(app, repository, size = (56 * prefs.iconScale).dp)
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

            if (prefs.showDock && dockApps.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.Black.copy(alpha = 0.32f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.forEach { app ->
                            Box(
                                modifier = Modifier.combinedClickable(
                                    onClick = { repository.launch(app) },
                                    onLongClick = { menuApp = app }
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                AppIconView(app, repository, size = (52 * prefs.iconScale).dp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpenSettings) {
                    Text("⚙ Settings", color = Color(0xFFD4D4D8), fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onOpenDrawer) {
                    Text("All apps ↑", color = accent.color, fontWeight = FontWeight.Bold)
                }
            }

            // Small hint
            Text(
                text = "Swipe up for drawer · Swipe down for notifications",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(8.dp))
        }

        menuApp?.let { app ->
            ModalBottomSheet(onDismissRequest = { menuApp = null }) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIconView(app, repository, size = 52.dp)
                        Spacer(Modifier.size(14.dp))
                        Column {
                            Text(app.label, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = Color(0xFFA1A1AA))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = { repository.launch(app); menuApp = null }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (prefs.favorites.contains(app.key)) "★ Favorited — tap to remove" else "★ Add to favorites", color = Color.White)
                    }
                    TextButton(onClick = { onToggleFavorite(app); menuApp = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("Toggle favorite", color = Color.White)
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

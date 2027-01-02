package com.atharva.launcher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atharva.launcher.data.Accent
import com.atharva.launcher.data.InstalledApp
import com.atharva.launcher.data.LauncherPrefs
import com.atharva.launcher.ui.AppIconView
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Wave list — the unique, Niagara-speed home.
 *
 * Unique twists vs. a copy:
 * 1) Left thumb-rail: vertical A–Z scrubber you drag with your thumb to jump sections.
 * 2) Wave indent: alternating rows indent slightly (sine ease) — feels like a flowing list.
 * 3) Built-in "Frequent" + "Favorites" waves at the top, alphabetical after, all inline.
 * 4) Wave actions row: tap a first letter fast-jump chips.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WaveList(
    apps: List<InstalledApp>,
    prefs: LauncherPrefs,
    repository: com.atharva.launcher.data.AppRepository,
    accent: Accent,
    onLaunchRecord: (String) -> Unit,
    onLongPress: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val state = rememberLazyListState()

    fun buzz() {
        try { haptics.performHapticFeedback(HapticFeedbackType.LongPress) } catch (e: Exception) { /* ignore */ }
    }
    fun launch(app: InstalledApp) {
        buzz()
        onLaunchRecord(app.key)
        repository.launch(app)
    }

    val frequent = remember(apps, prefs.lastUsed, prefs.recentApps) {
        val recentKeys = prefs.recentApps
        val byKey = apps.associateBy { it.key }
        val fromRecent = recentKeys.mapNotNull { byKey[it] }
        val sortedByUse = apps.sortedByDescending { prefs.lastUsed[it.key] ?: 0L }
        (fromRecent + sortedByUse).distinctBy { it.key }.take(6)
    }
    val favorites = remember(apps, prefs.favorites) {
        val byKey = apps.associateBy { it.key }
        prefs.favorites.mapNotNull { byKey[it] }
    }
    val ordered = remember(apps, frequent, favorites) {
        val seen = mutableSetOf<String>()
        val out = mutableListOf<Triple<String, InstalledApp?, Int>>()
        fun pushSection(title: String, list: List<InstalledApp>) {
            if (list.isEmpty()) return
            out.add(Triple(title, null, -1))
            list.forEach { app ->
                if (seen.add(app.key)) out.add(Triple(title, app, 0))
            }
        }
        pushSection("Frequent", frequent)
        pushSection("Favorites", favorites)
        val rest = apps.filter { it.key !in seen }
        val letters = rest.groupBy { it.label.firstOrNull()?.uppercaseChar()?.toString() ?: "#" }
        letters.keys.sorted().forEach { letter ->
            val list = letters[letter]!!.sortedBy { it.label.lowercase() }
            pushSection(letter, list)
        }
        out
    }

    val letterIndex = remember(ordered) {
        val map = mutableMapOf<String, Int>()
        ordered.forEachIndexed { idx, (title, app, _) ->
            if (app == null && title !in map) map[title] = idx
        }
        map
    }
    val letters = listOf("★", "♥") + ('A'..'Z').map { it.toString() }

    var scrubbing by remember { mutableStateOf<String?>(null) }

    Row(modifier = modifier.fillMaxSize()) {
        // Wave list (scrollable) with alternating indent
        LazyColumn(
            state = state,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(ordered, key = { item -> item.second?.key ?: "h-${item.first}-${item.hashCode()}" }) { (title, app, _) ->
                if (app == null) {
                    Text(
                        text = when (title) {
                            "Frequent" -> "★  FREQUENT"
                            "Favorites" -> "♥  FAVORITES"
                            else -> title
                        },
                        color = accent.color,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(start = 18.dp, top = 14.dp, bottom = 4.dp)
                    )
                } else {
                    val idxInSection = ordered.indexOfFirst { it.second?.key == app.key }
                    val indent = (8 + (kotlin.math.sin(idxInSection * 0.9) * 6)).coerceIn(2.0, 16.0).dp
                    val isFav = prefs.favorites.contains(app.key)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indent, end = 8.dp, top = 3.dp, bottom = 3.dp)
                            .combinedClickable(
                                onClick = { launch(app) },
                                onLongClick = { buzz(); onLongPress(app) }
                            )
                    ) {
                        AppIconView(app, repository, size = (44 * prefs.iconScale).dp, shapeName = prefs.iconShape)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = app.label,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isFav) {
                            Text("★", color = Color(0xFFFBBF24), fontSize = 16.sp)
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(90.dp))
            }
        }

        // Thumb rail: drag to jump letters (unique navigator)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val fraction = (change.position.y / h).coerceIn(0f, 1f)
                        val li = (fraction * letters.size).toInt().coerceIn(0, letters.size - 1)
                        val letter = letters[li]
                        scrubbing = letter
                        val targetTitle = when (letter) {
                            "★" -> "Frequent"
                            "♥" -> "Favorites"
                            else -> letter
                        }
                        letterIndex[targetTitle]?.let { idx ->
                            scope.launch { state.animateScrollToItem(idx) }
                        }
                    }
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitPointerEvent()
                            val pos = down.changes.firstOrNull()?.position ?: continue
                            if (!down.changes.first().pressed) { scrubbing = null; continue }
                            val h = size.height.toFloat()
                            val fraction = (pos.y / h).coerceIn(0f, 1f)
                            val li = (fraction * letters.size).toInt().coerceIn(0, letters.size - 1)
                            scrubbing = letters[li]
                        }
                    }
                }
        ) {
            letters.forEach { letter ->
                val active = scrubbing == letter
                Text(
                    text = letter,
                    color = if (active) Color.White else accent.color.copy(alpha = 0.75f),
                    fontSize = if (active) 15.sp else 12.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 1.dp)
                )
            }
        }
    }

    if (scrubbing != null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Surface(shape = RoundedCornerShape(20.dp), color = accent.color.copy(alpha = 0.92f)) {
                Text(
                    text = scrubbing!!,
                    color = Color.White,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp)
                )
            }
        }
    }
}

/** First-letter quick chips row (unique wave fast-jump). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WaveLetterChips(
    letters: List<String>,
    accent: Accent,
    onJump: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        letters.take(10).forEach { letter ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.06f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize().combinedClickable(onClick = { onJump(letter) })
                ) {
                    Text(letter, color = accent.color, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }
    }
}

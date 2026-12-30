package com.atharva.launcher.ui.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atharva.launcher.data.Accent
import com.atharva.launcher.data.InstalledApp
import com.atharva.launcher.data.LauncherPrefs
import com.atharva.launcher.ui.AppIconView

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DrawerScreen(
    visibleApps: List<InstalledApp>,
    allAppsCount: Int,
    prefs: LauncherPrefs,
    repository: com.atharva.launcher.data.AppRepository,
    accent: Accent,
    query: String,
    onQueryChange: (String) -> Unit,
    onToggleFavorite: (InstalledApp) -> Unit,
    onHideApp: (InstalledApp) -> Unit,
    onUnhideApp: (InstalledApp) -> Unit,
    onLaunchRecord: (String) -> Unit = {},
    onClose: () -> Unit,
    focusSearch: Boolean = true
) {
    val focusRequester = remember { FocusRequester() }
    var menuApp by remember { mutableStateOf<InstalledApp?>(null) }

    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Surface(
        color = Color(0xFF0B0B12).copy(alpha = 0.97f),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    text = "All apps",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "↓ Close",
                    color = accent.color,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.combinedClickable(onClick = onClose)
                )
            }
            Text(
                text = if (visibleApps.isEmpty()) "No apps found" else "${visibleApps.size} apps",
                color = Color(0xFFA1A1AA),
                fontSize = 13.sp
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search apps…", color = Color(0xFF71717A)) },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.07f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.07f),
                    focusedBorderColor = accent.color,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = accent.color
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            Spacer(Modifier.height(14.dp))

            if (visibleApps.isEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (query.isBlank()) "No apps visible." else "Nothing matches “$query”.",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Hidden apps stay hidden until you unhide them from Settings.",
                        color = Color(0xFFA1A1AA),
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val cols = prefs.gridCols.coerceIn(3, 6)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(visibleApps, key = { it.key }) { app ->
                        val isFav = prefs.favorites.contains(app.key)
                        val isHidden = prefs.hidden.contains(app.key)
                        Column(
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                            modifier = Modifier.combinedClickable(
                                onClick = { onLaunchRecord(app.key); repository.launch(app) },
                                onLongClick = { menuApp = app }
                            )
                        ) {
                            BoxWithFav(app, isFav, repository, prefs)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            if (isHidden) {
                                Text("hidden", color = Color(0xFF71717A), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        menuApp?.let { app ->
            val isFav = prefs.favorites.contains(app.key)
            val isHidden = prefs.hidden.contains(app.key)
            ModalBottomSheet(onDismissRequest = { menuApp = null }) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        AppIconView(app, repository, size = 52.dp)
                        Spacer(Modifier.size(14.dp))
                        Column {
                            Text(app.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(app.packageName, color = Color(0xFFA1A1AA), fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    TextButton(onClick = { onToggleFavorite(app); menuApp = null }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isFav) "★ Remove from favorites" else "☆ Add to favorites", color = Color.White)
                    }
                    TextButton(onClick = { repository.appInfo(app); menuApp = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("App info", color = Color.White)
                    }
                    TextButton(
                        onClick = {
                            if (isHidden) onUnhideApp(app) else onHideApp(app)
                            menuApp = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isHidden) "Unhide app" else "Hide from drawer", color = if (isHidden) Color.White else Color(0xFFFCA5A5))
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun BoxWithFav(
    app: InstalledApp,
    isFav: Boolean,
    repository: com.atharva.launcher.data.AppRepository,
    prefs: LauncherPrefs
) {
    androidx.compose.foundation.layout.Box {
        AppIconView(app, repository, size = (56 * prefs.iconScale).dp, shapeName = prefs.iconShape)
        if (isFav) {
            Text(
                text = "★",
                color = Color(0xFFFBBF24),
                fontSize = 14.sp,
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.TopEnd)
                    .padding(2.dp)
            )
        }
    }
}

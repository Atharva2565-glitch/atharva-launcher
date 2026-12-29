package com.atharva.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atharva.launcher.data.Accent
import com.atharva.launcher.data.InstalledApp
import com.atharva.launcher.data.LauncherPrefs
import com.atharva.launcher.ui.AppIconView

@Composable
fun SettingsScreen(
    prefs: LauncherPrefs,
    allApps: List<InstalledApp>,
    repository: com.atharva.launcher.data.AppRepository,
    onBack: () -> Unit,
    onUpdate: ((LauncherPrefs) -> LauncherPrefs) -> Unit,
    onUnhide: (InstalledApp) -> Unit,
    onResetHome: () -> Unit,
    onOpenDefaultHome: () -> Unit,
    onOpenLockInfo: () -> Unit
) {
    val accent = prefs.accent
    Surface(color = Color(0xFF0B0B12), modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "← Back",
                    color = accent.color,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onBack() }
                )
                Spacer(Modifier.size(16.dp))
                Text("Settings", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle("Launcher basics")
            SettingRow("Use as default Home app", "Opens Android's default-apps screen") {
                Button(
                    onClick = onOpenDefaultHome,
                    colors = ButtonDefaults.buttonColors(containerColor = accent.color)
                ) { Text("Set default", color = Color.White, fontWeight = FontWeight.Bold) }
            }
            SettingRow("Show dock", "Bottom quick-apps bar on home") {
                Toggle(prefs.showDock, accent) { v -> onUpdate { it.copy(showDock = v) } }
            }
            SettingRow("Show clock seconds", "Live seconds in the big clock") {
                Toggle(prefs.showClockSeconds, accent) { v -> onUpdate { it.copy(showClockSeconds = v) } }
            }

            Spacer(Modifier.height(14.dp))
            SectionTitle("Gestures")
            SettingRow("Swipe down → notifications", "Pull-down gesture on home") {
                Toggle(prefs.gestureNotif, accent) { v -> onUpdate { it.copy(gestureNotif = v) } }
            }
            SettingRow("Swipe up → app drawer", "Open all apps with an upward flick") {
                Toggle(prefs.gestureDrawer, accent) { v -> onUpdate { it.copy(gestureDrawer = v) } }
            }
            SettingRow("Double-tap → lock screen", "Needs device-admin permission (tap to learn)") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Info", color = accent.color, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onOpenLockInfo() }.padding(end = 10.dp))
                    Toggle(prefs.doubleTapLock, accent) { v -> onUpdate { it.copy(doubleTapLock = v) } }
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionTitle("Look & feel")
            Text("Accent color", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Accent.entries.forEach { a ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(a.color)
                                .border(if (a == accent) 3.dp else 1.dp, if (a == accent) Color.White else Color(0xFF3F3F46), CircleShape)
                                .clickable { onUpdate { it.copy(accent = a) } }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(a.label, color = if (a == accent) Color.White else Color(0xFFA1A1AA), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("Grid columns: ${prefs.gridCols}", color = Color.White, fontWeight = FontWeight.Bold)
            Slider(
                value = prefs.gridCols.toFloat(),
                onValueChange = { v -> onUpdate { it.copy(gridCols = v.toInt().coerceIn(3, 6)) } },
                valueRange = 3f..6f,
                steps = 2,
                colors = SliderDefaults.colors(thumbColor = accent.color, activeTrackColor = accent.color)
            )

            Spacer(Modifier.height(8.dp))
            Text("Icon size: ${(prefs.iconScale * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold)
            Slider(
                value = prefs.iconScale,
                onValueChange = { v -> onUpdate { it.copy(iconScale = v.coerceIn(0.8f, 1.3f)) } },
                valueRange = 0.8f..1.3f,
                colors = SliderDefaults.colors(thumbColor = accent.color, activeTrackColor = accent.color)
            )

            Spacer(Modifier.height(14.dp))
            SectionTitle("Hidden apps")
            val hiddenApps = allApps.filter { prefs.hidden.contains(it.key) }
            if (hiddenApps.isEmpty()) {
                Text("No hidden apps.", color = Color(0xFFA1A1AA), fontSize = 14.sp)
            } else {
                hiddenApps.forEach { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconView(app, repository, size = 40.dp)
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(app.packageName, color = Color(0xFF71717A), fontSize = 12.sp)
                        }
                        Text(
                            "Unhide", color = accent.color, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onUnhide(app) }.padding(8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionTitle("Home button")
            Text(
                "Pressing Home returns here. To switch back to Samsung One UI: Settings → Apps → Default apps → Home app.",
                color = Color(0xFFA1A1AA), fontSize = 14.sp, lineHeight = 20.sp
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onResetHome,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF27272A)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset to home page", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun SettingRow(title: String, subtitle: String, trailing: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.04f),
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = Color(0xFFA1A1AA), fontSize = 13.sp)
            }
            trailing()
        }
    }
}

@Composable
private fun Toggle(checked: Boolean, accent: Accent, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = accent.color,
            uncheckedThumbColor = Color(0xFFD4D4D8),
            uncheckedTrackColor = Color(0xFF3F3F46)
        )
    )
}

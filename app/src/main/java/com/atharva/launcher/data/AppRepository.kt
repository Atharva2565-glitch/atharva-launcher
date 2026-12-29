package com.atharva.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(
    val label: String,
    val packageName: String,
    val className: String
) {
    val component: ComponentName get() = ComponentName(packageName, className)
    val key: String get() = "$packageName/$className"
}

class AppRepository(private val context: Context) {

    private val pm: PackageManager get() = context.packageManager

    suspend fun loadLaunchableApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val infos = try {
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        } catch (e: Exception) {
            try {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            } catch (e2: Exception) {
                emptyList()
            }
        }
        val selfPkg = context.packageName
        val seen = mutableSetOf<String>()
        val apps = mutableListOf<InstalledApp>()
        for (info in infos) {
            val pkg = info.activityInfo.packageName
            if (pkg == selfPkg) continue
            val cls = info.activityInfo.name
            val key = "$pkg/$cls"
            if (!seen.add(key)) continue
            val label = info.loadLabel(pm).toString().ifBlank { pkg }
            apps.add(InstalledApp(label = label, packageName = pkg, className = cls))
        }
        apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    fun iconFor(app: InstalledApp): Drawable? = try {
        pm.getActivityIcon(app.component)
    } catch (e: Exception) {
        try { pm.getApplicationIcon(app.packageName) } catch (e2: Exception) { null }
    }

    fun launch(app: InstalledApp): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = app.component
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            val fallback = pm.getLaunchIntentForPackage(app.packageName)
            if (fallback != null) {
                try {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                    true
                } catch (e2: Exception) { false }
            } else false
        }
    }

    fun appInfo(app: InstalledApp) {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.parse("package:${app.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try { context.startActivity(intent) } catch (e: Exception) { /* ignore */ }
    }

    fun isSystemApp(packageName: String): Boolean = try {
        val ai = pm.getApplicationInfo(packageName, 0)
        ai.flags and ApplicationInfo.FLAG_SYSTEM != 0
    } catch (e: Exception) { false }
}

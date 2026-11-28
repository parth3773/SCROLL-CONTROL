package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.domain.model.ContentCategory
import com.example.domain.model.InstalledAppInfo

class InstalledAppsProvider(private val context: Context) {

    private val knownDistractingPackages = ContentCategory.knownSocialPackages + setOf(
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.pinterest",
        "tv.twitch.android.app",
        "com.netflix.mediaclient",
        "com.discord",
        "com.whatsapp",
        "org.telegram.messenger",
        "com.tumblr"
    )

    fun getLaunchableApps(todayUsageByPackage: Map<String, Long> = emptyMap()): List<InstalledAppInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        }

        val seenPackages = HashSet<String>()
        val result = ArrayList<InstalledAppInfo>(resolveInfos.size)

        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seenPackages.add(pkg)) continue
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            result.add(
                InstalledAppInfo(
                    packageName = pkg,
                    appName = label,
                    icon = icon,
                    isSocialOrDistracting = isDistractingPackage(pkg),
                    todayUsageMillis = todayUsageByPackage[pkg] ?: 0L
                )
            )
        }

        return result.sortedWith(
            compareByDescending<InstalledAppInfo> { it.todayUsageMillis }
                .thenByDescending { it.isSocialOrDistracting }
                .thenBy { it.appName.lowercase() }
        )
    }

    fun getAppName(packageName: String): String {
        val pm = context.packageManager
        return runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString()
        }.getOrDefault(packageName)
    }

    fun isDistractingPackage(packageName: String): Boolean {
        return packageName in knownDistractingPackages ||
            packageName.contains("game", ignoreCase = true)
    }
}

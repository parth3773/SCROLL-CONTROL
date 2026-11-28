package com.example.system

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import java.time.LocalDate

data class AppNetworkBytes(
    val mobileBytes: Long = 0L,
    val wifiBytes: Long = 0L
)

class NetworkUsageHelper(private val context: Context) {

    fun queryDailyNetworkBytesByPackage(
        packages: Collection<String>,
        date: LocalDate = LocalDate.now()
    ): Map<String, AppNetworkBytes> {
        if (!PermissionHelper.hasUsageStatsPermission(context)) return emptyMap()
        val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
            ?: return emptyMap()

        val startMs = TimeUtils.startOfDayMillis(date)
        val endMs = if (date == LocalDate.now()) {
            System.currentTimeMillis()
        } else {
            TimeUtils.endOfDayMillis(date)
        }
        if (endMs <= startMs) return emptyMap()

        val uidToPkg = buildUidMap(packages)
        if (uidToPkg.isEmpty()) return emptyMap()

        val mobileByUid = queryTransportSummary(nsm, ConnectivityManager.TYPE_MOBILE, startMs, endMs)
        val wifiByUid = queryTransportSummary(nsm, ConnectivityManager.TYPE_WIFI, startMs, endMs)

        val result = HashMap<String, AppNetworkBytes>(uidToPkg.size)
        for ((uid, pkg) in uidToPkg) {
            val mobile = mobileByUid[uid] ?: 0L
            val wifi = wifiByUid[uid] ?: 0L
            if (mobile > 0L || wifi > 0L) {
                result[pkg] = AppNetworkBytes(mobileBytes = mobile, wifiBytes = wifi)
            }
        }
        return result
    }

    private fun queryTransportSummary(
        nsm: NetworkStatsManager,
        networkType: Int,
        startMs: Long,
        endMs: Long
    ): Map<Int, Long> {
        val map = HashMap<Int, Long>()
        runCatching {
            val stats = nsm.querySummary(networkType, null, startMs, endMs)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val uid = bucket.uid
                val bytes = bucket.rxBytes + bucket.txBytes
                if (bytes > 0L) {
                    map[uid] = (map[uid] ?: 0L) + bytes
                }
            }
            stats.close()
        }
        return map
    }

    private fun buildUidMap(packages: Collection<String>): Map<Int, String> {
        val pm = context.packageManager
        val map = HashMap<Int, String>()
        for (pkg in packages) {
            runCatching {
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(pkg, 0)
                }
                map.putIfAbsent(appInfo.uid, pkg)
            }
        }
        return map
    }
}

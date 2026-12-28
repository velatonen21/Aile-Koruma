package com.ailekoruma.child.screentime

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import androidx.work.*
import com.ailekoruma.child.lock.AppBlockOverlayActivity
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * UsageStatsManager ile gercek zamanli uygulama kullanim suresini olcer.
 * Limit asildiginda ilgili uygulamayi tam ekran bir engelleme overlay'i ile
 * kapatir (uygulamayi "force stop" etmez - sistemi kararsizlastirmaz -
 * sadece erisimi engeller).
 */
object ScreenTimeManager {

    private var currentLimits: Map<String, Int> = emptyMap()

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Sunucudan gelen yeni limitleri uygular ve periyodik kontrol worker'ini kurar. */
    fun applyLimits(context: Context, limits: Map<String, Int>) {
        currentLimits = limits
        val request = PeriodicWorkRequestBuilder<ScreenTimeCheckWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork("screen_time_check", ExistingPeriodicWorkPolicy.REPLACE, request)
    }

    fun limits(): Map<String, Int> = currentLimits

    /** Bugun o paketin kac dakika kullanildigini dondurur. */
    fun usedMinutesToday(context: Context, packageName: String): Int {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, System.currentTimeMillis())
        val totalMs = stats.filter { it.packageName == packageName }.sumOf { it.totalTimeInForeground }
        return (totalMs / 60000).toInt()
    }

    fun checkAndEnforce(context: Context) {
        currentLimits.forEach { (pkg, limitMinutes) ->
            if (usedMinutesToday(context, pkg) >= limitMinutes) {
                val intent = Intent(context, AppBlockOverlayActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(AppBlockOverlayActivity.EXTRA_PACKAGE, pkg)
                context.startActivity(intent)
            }
        }
    }
}

class ScreenTimeCheckWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        ScreenTimeManager.checkAndEnforce(applicationContext)
        return Result.success()
    }
}

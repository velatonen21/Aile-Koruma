package com.ailekoruma.child.sync

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

/**
 * YEDEK senkron mekanizmasi. FCM push mesaji her zaman anlik ulasamayabilir
 * (cihaz derin uyku/Doze modunda, ag gecici kesildi, mesaj dusuruldu vb.).
 * Bu worker, mesaj kacsa bile en gec birkac dakika icinde sunucudaki guncel
 * durumu cekip uygulayarak "kilit kendiliginden acik kaliyor" sorununu
 * KOKTEN cozer: cihaz hicbir zaman uzun sure stale (eski) durumda kalmaz.
 */
class SyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val state = ApiClient.fetchState(applicationContext) ?: return Result.retry()
        StateApplier.apply(applicationContext, state)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "device_state_reconciliation"

        /** Uygulama baslangicinda, boot'ta ve ag baglantisi degistiginde cagrilir. */
        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            // 15 dakika WorkManager'in izin verdigi minimum periyottur. Anlik
            // komutlar zaten FCM ile saniyeler icinde ulasir; bu sadece yedek.
            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request
            )
        }

        /** FCM mesaji geldiginde veya BootReceiver'da hizli, tek seferlik senkron icin. */
        fun runOnce(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}

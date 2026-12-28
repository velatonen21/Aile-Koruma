package com.ailekoruma.child.lock

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ailekoruma.child.R

/**
 * ANA SIKAYETIN COZUMU: Kilit durumu burada START_STICKY foreground servis
 * olarak tutulur. Sistem bellek nedeniyle servisi oldurse bile Android
 * otomatik olarak yeniden baslatir (START_STICKY), ve servis yeniden
 * basladiginda LocalStateStore'dan (fail-safe) son bilinen kilit durumunu
 * HEMEN tekrar uygular - "bir sure kilit islevsiz kaliyor" bosluguhasil
 * olmaz.
 */
class LockForegroundService : Service() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val shouldLock = intent?.getBooleanExtra(EXTRA_LOCK, false) ?: false
        val reason = intent?.getStringExtra(EXTRA_REASON) ?: "Ebeveyn tarafindan kilitlendi"

        startForeground(NOTIFICATION_ID, buildNotification(shouldLock, reason))

        if (shouldLock) {
            val lockIntent = Intent(this, LockOverlayActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(LockOverlayActivity.EXTRA_REASON, reason)
            }
            startActivity(lockIntent)
        } else {
            LockOverlayActivity.dismiss()
        }
        return START_STICKY // sistem servisi oldururse otomatik yeniden baslat
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(locked: Boolean, reason: String): Notification {
        val text = if (locked) "Cihaz kilitli: $reason" else "Aile Koruma aktif"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Aile Koruma")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_shield)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Aile Koruma Durumu", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "lock_status"
        private const val NOTIFICATION_ID = 1001
        private const val EXTRA_LOCK = "extra_lock"
        private const val EXTRA_REASON = "extra_reason"

        fun lock(context: Context, reason: String) {
            val intent = Intent(context, LockForegroundService::class.java)
                .putExtra(EXTRA_LOCK, true)
                .putExtra(EXTRA_REASON, reason)
            context.startForegroundService(intent)
        }

        fun unlock(context: Context) {
            val intent = Intent(context, LockForegroundService::class.java)
                .putExtra(EXTRA_LOCK, false)
            context.startForegroundService(intent)
        }
    }
}

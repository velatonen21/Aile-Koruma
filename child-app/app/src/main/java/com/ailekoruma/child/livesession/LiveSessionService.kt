package com.ailekoruma.child.livesession

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ailekoruma.child.R

/**
 * SEFFAF canli ses/goruntu modulu (Bolum 3). Onemli tasarim kararlari:
 *
 * 1. Android'in zorunlu kildigi mikrofon/kamera gostergesi (yesil nokta /
 *    durum cubugu simgesi) HER ZAMAN gorunur - bu gizlenemez ve gizlenmeye
 *    calisilmaz. Ayrica kendi bildirimimizi de gosteririz.
 * 2. Oturum sert bir tavanla SINIRLIDIR (varsayilan + en fazla 120 saniye,
 *    backend tarafinda da zaten sert tavanli - bkz. commands.js).
 * 3. Sure dolunca OTOMATIK olarak durur; sonsuz/surekli dinleme YOKTUR.
 *
 * Gercek ses/video yakalama ve WebRTC/akis implementasyonu bu iskeletin
 * disindadir (MediaRecorder veya WebRTC kutuphanesi entegrasyonu gerektirir);
 * buradaki servis, yasam dongusunu ve zorunlu seffaflik/sure sinirini
 * dogru sekilde yonetir.
 */
class LiveSessionService : Service() {

    private var timer: CountDownTimer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val mode = intent?.getStringExtra(EXTRA_MODE) ?: "audio"
        val duration = (intent?.getIntExtra(EXTRA_DURATION, 120) ?: 120).coerceAtMost(120)

        createChannel()
        val fgType = if (mode == "video")
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA or android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        else
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE

        startForeground(NOTIFICATION_ID, buildNotification(mode), fgType)

        // TODO: gercek yakalama/akis (MediaRecorder / WebRTC) burada baslatilir.

        timer = object : CountDownTimer(duration * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {}
            override fun onFinish() = stopSelf()
        }.start()

        return START_NOT_STICKY // oturum tekrar baslamaz, her seferinde acikca istenmelidir
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(mode: String): Notification {
        val text = if (mode == "video") "Canli goruntu aktif (en fazla 2 dk)" else "Canli ses aktif (en fazla 2 dk)"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Aile Koruma")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_shield)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Canli Oturum", NotificationManager.IMPORTANCE_HIGH)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "live_session"
        private const val NOTIFICATION_ID = 1003
        private const val EXTRA_MODE = "extra_mode"
        private const val EXTRA_DURATION = "extra_duration"

        fun start(context: Context, mode: String, durationSeconds: Int) {
            val intent = Intent(context, LiveSessionService::class.java)
                .putExtra(EXTRA_MODE, mode)
                .putExtra(EXTRA_DURATION, durationSeconds)
            context.startForegroundService(intent)
        }
    }
}

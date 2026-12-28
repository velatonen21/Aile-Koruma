package com.ailekoruma.child.location

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ailekoruma.child.R
import com.google.android.gms.location.*

/**
 * Konum paylasimi her zaman cihazda gorunen kalici bir bildirimle calisir
 * (gizli degildir). Pil tuketimini azaltmak icin uyarlamali araliklarla
 * (PRIORITY_BALANCED_POWER_ACCURACY) calisir.
 */
class LocationForegroundService : Service() {

    private lateinit var fusedClient: FusedLocationProviderClient
    private lateinit var callback: LocationCallback

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        createChannel()
    }

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())

        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 5 * 60_000L)
            .setMinUpdateIntervalMillis(60_000L)
            .build()

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { LocationReporter.reportToServer(applicationContext, it) }
            }
        }
        fusedClient.requestLocationUpdates(request, callback, mainLooper)
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { fusedClient.removeLocationUpdates(callback) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Aile Koruma")
            .setContentText("Konum paylasimi aktif")
            .setSmallIcon(R.drawable.ic_shield)
            .setOngoing(true)
            .build()

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Konum", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "location_status"
        private const val NOTIFICATION_ID = 1002

        fun reportOnce(context: Context) {
            context.startForegroundService(Intent(context, LocationForegroundService::class.java))
        }
    }
}

package com.ailekoruma.child.fcm

import com.ailekoruma.child.livesession.LiveSessionService
import com.ailekoruma.child.sync.ApiClient
import com.ailekoruma.child.sync.SyncWorker
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.json.JSONObject

/**
 * Backend'den gelen YUKSEK ONCELIKLI veri mesajlarini dinler. Bir komut
 * geldiginde ASLA mesajin govdesindeki veriyi dogrudan "gercek" kabul
 * etmeyiz - bunun yerine hemen sunucudan GUNCEL durumu cekip uygularlariz
 * (SyncWorker.runOnce). Bu, iki yolun (push + periyodik) HER ZAMAN AYNI
 * sonuca varmasini saglar.
 */
class ChildFcmService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val command = message.data["command"] ?: return

        when (command) {
            "LOCK", "UNLOCK", "SET_SCREEN_TIME", "SYNC_NOW" -> {
                // Guncel durumu sunucudan cek ve uygula - mesajin kendi
                // icerigine degil, her zaman sunucuya guveniriz.
                SyncWorker.runOnce(applicationContext)
            }
            "START_LIVE_AUDIO" -> {
                val payload = JSONObject(message.data["payload"] ?: "{}")
                LiveSessionService.start(applicationContext, mode = "audio",
                    durationSeconds = payload.optInt("durationSeconds", 120))
            }
            "START_LIVE_VIDEO" -> {
                val payload = JSONObject(message.data["payload"] ?: "{}")
                LiveSessionService.start(applicationContext, mode = "video",
                    durationSeconds = payload.optInt("durationSeconds", 120))
            }
            "REQUEST_LOCATION" -> {
                com.ailekoruma.child.location.LocationForegroundService.reportOnce(applicationContext)
            }
        }
    }

    override fun onNewToken(token: String) {
        // Token rotasyonunda sunucuyu guncelle; aksi halde push komutlari
        // ulasmaz ve sadece 15 dakikalik periyodik senkrona kalir.
        ApiClient.updateFcmToken(applicationContext, token)
    }
}

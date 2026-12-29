package com.ailekoruma.child.sync

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Backend ile iletisim. Token EncryptedSharedPreferences'ta saklanir (cihaz
 * calinirsa bile token'a kolay erisilemez).
 *
 * BASE_URL'i kendi backend adresinizle degistirin (bkz. docs/KURULUM.md).
 */
object ApiClient {
    private const val BASE_URL = "https://api.aile-koruma-sizin-alan-adiniz.com"
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    private fun prefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context, "secure_prefs", masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveCredentials(context: Context, deviceId: String, token: String) {
        prefs(context).edit().putString("deviceId", deviceId).putString("token", token).apply()
    }

    fun deviceId(context: Context): String? = prefs(context).getString("deviceId", null)
    fun token(context: Context): String? = prefs(context).getString("token", null)

    /**
     * SUNUCU OTORITER DURUM: kilit/ekran suresi/geofence durumunu sunucudan
     * SENKRON olarak ceker. Hem FCM mesaji geldiginde hem de SyncWorker
     * periyodik calistiginda cagrilir - IKI YOL DA AYNI SONUCA VARIR.
     */
    fun fetchState(context: Context): DeviceState? {
        val deviceId = deviceId(context) ?: return null
        val token = token(context) ?: return null
        val request = Request.Builder()
            .url("$BASE_URL/devices/$deviceId/state")
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            return gson.fromJson(body, DeviceState::class.java)
        }
    }

    fun completePairing(context: Context, code: String, fcmToken: String, deviceModel: String): Boolean {
        val json = gson.toJson(mapOf("code" to code, "fcmToken" to fcmToken, "deviceModel" to deviceModel))
        val request = Request.Builder()
            .url("$BASE_URL/devices/pair/complete")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return false
            val body = response.body?.string() ?: return false
            val map = gson.fromJson(body, Map::class.java)
            val deviceId = map["deviceId"] as? String ?: return false
            val token = map["token"] as? String ?: return false
            saveCredentials(context, deviceId, token)
            return true
        }
    }

    fun updateFcmToken(context: Context, fcmToken: String) {
        val deviceId = deviceId(context) ?: return
        val token = token(context) ?: return
        val json = gson.toJson(mapOf("fcmToken" to fcmToken))
        val request = Request.Builder()
            .url("$BASE_URL/devices/$deviceId/fcm-token")
            .addHeader("Authorization", "Bearer $token")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        runCatching { client.newCall(request).execute().close() }
    }
}

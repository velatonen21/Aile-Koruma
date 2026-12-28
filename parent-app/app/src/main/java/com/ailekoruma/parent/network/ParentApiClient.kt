package com.ailekoruma.parent.network

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.ailekoruma.parent.model.Device
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Ebeveyn uygulamasindan backend'e istekler. BASE_URL'i kendi deploy
 * ettiginiz backend adresiyle degistirin (bkz. docs/KURULUM.md).
 */
object ParentApiClient {
    private const val BASE_URL = "https://api.aile-koruma-sizin-alan-adiniz.com"
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    private fun prefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        return EncryptedSharedPreferences.create(
            context, "parent_secure_prefs", masterKey, context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun token(context: Context): String? = prefs(context).getString("token", null)
    private fun saveToken(context: Context, token: String) {
        prefs(context).edit().putString("token", token).apply()
    }
    fun isLoggedIn(context: Context): Boolean = token(context) != null
    fun logout(context: Context) { prefs(context).edit().clear().apply() }

    private fun authedRequest(context: Context, path: String) =
        Request.Builder().url("$BASE_URL$path").addHeader("Authorization", "Bearer ${token(context)}")

    fun login(context: Context, email: String, password: String): Boolean {
        val json = gson.toJson(mapOf("email" to email, "password" to password))
        val request = Request.Builder().url("$BASE_URL/auth/login")
            .post(json.toRequestBody("application/json".toMediaType())).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return false
            val body = gson.fromJson(resp.body?.string(), Map::class.java)
            saveToken(context, body["token"] as String)
            return true
        }
    }

    fun register(context: Context, email: String, password: String, familyName: String): Boolean {
        val json = gson.toJson(mapOf("email" to email, "password" to password, "familyName" to familyName))
        val request = Request.Builder().url("$BASE_URL/auth/register")
            .post(json.toRequestBody("application/json".toMediaType())).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return false
            val body = gson.fromJson(resp.body?.string(), Map::class.java)
            saveToken(context, body["token"] as String)
            return true
        }
    }

    fun listDevices(context: Context): List<Device> {
        val request = authedRequest(context, "/devices").get().build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string() ?: return emptyList()
            val wrapper = gson.fromJson(body, Map::class.java)
            val devicesJson = gson.toJson(wrapper["devices"])
            val type = object : TypeToken<List<Device>>() {}.type
            return gson.fromJson(devicesJson, type)
        }
    }

    fun startPairing(context: Context): String? {
        val request = authedRequest(context, "/devices/pair/start")
            .post("".toRequestBody(null)).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = gson.fromJson(resp.body?.string(), Map::class.java)
            return body["code"] as? String
        }
    }

    fun lock(context: Context, deviceId: String, reason: String) {
        postJson(context, "/commands/$deviceId/lock", mapOf("reason" to reason))
    }

    fun unlock(context: Context, deviceId: String) {
        postJson(context, "/commands/$deviceId/unlock", emptyMap())
    }

    fun setScreenTime(context: Context, deviceId: String, limits: Map<String, Int>) {
        postJson(context, "/commands/$deviceId/screen-time", mapOf("limits" to limits))
    }

    fun startLiveSession(context: Context, deviceId: String, mode: String) {
        postJson(context, "/commands/$deviceId/live-session", mapOf("mode" to mode, "durationSeconds" to 120))
    }

    private fun postJson(context: Context, path: String, body: Map<String, Any>) {
        val json = gson.toJson(body)
        val request = Request.Builder().url("$BASE_URL$path")
            .addHeader("Authorization", "Bearer ${token(context)}")
            .post(json.toRequestBody("application/json".toMediaType())).build()
        runCatching { client.newCall(request).execute().close() }
    }
}

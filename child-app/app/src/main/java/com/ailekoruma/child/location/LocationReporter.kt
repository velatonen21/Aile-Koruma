package com.ailekoruma.child.location

import android.content.Context
import android.location.Location
import com.ailekoruma.child.sync.ApiClient
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

object LocationReporter {
    private val client = OkHttpClient()
    private val gson = Gson()

    fun reportToServer(context: Context, location: Location) {
        val deviceId = ApiClient.deviceId(context) ?: return
        val token = ApiClient.token(context) ?: return
        val json = gson.toJson(mapOf(
            "latitude" to location.latitude,
            "longitude" to location.longitude,
            "accuracy" to location.accuracy,
            "timestamp" to location.time,
        ))
        // Not: backend'de /devices/:id/location endpoint'i eklenmeli (bkz. commands.js'e benzer sekilde).
        val request = Request.Builder()
            .url("https://api.aile-koruma-sizin-alan-adiniz.com/devices/$deviceId/location")
            .addHeader("Authorization", "Bearer $token")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        runCatching { client.newCall(request).execute().close() }
    }
}

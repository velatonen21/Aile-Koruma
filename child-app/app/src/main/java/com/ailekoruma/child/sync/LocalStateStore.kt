package com.ailekoruma.child.sync

import android.content.Context
import com.google.gson.Gson

/**
 * Son bilinen sunucu durumunun yerel kopyasi. SADECE fail-safe amaclidir:
 * aga erisilemediginde cihaz bu degeri korur. Cihaz bu dosyayi KENDI BASINA
 * guncelleyemez - yalnizca StateApplier.apply() sunucudan gelen veriyle yazar.
 */
object LocalStateStore {
    private const val PREFS = "local_state_store"
    private const val KEY = "last_state_json"
    private val gson = Gson()

    fun save(context: Context, state: DeviceState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, gson.toJson(state)).apply()
    }

    fun load(context: Context): DeviceState? {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return null
        return runCatching { gson.fromJson(json, DeviceState::class.java) }.getOrNull()
    }
}

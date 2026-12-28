package com.ailekoruma.child

import android.app.Application
import com.ailekoruma.child.boot.BootReceiver

class ChildApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Uygulama her acildiginda (kullanici tarafindan veya sistem tarafindan)
        // ayni fail-safe + senkron akisini calistir.
        BootReceiver.ensureServicesRunning(this)
    }
}

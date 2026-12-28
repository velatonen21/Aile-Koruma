package com.ailekoruma.child.admin

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.ailekoruma.child.boot.BootReceiver

/**
 * Cihaz Device Owner olarak saglandiginda (factory reset + QR provisioning,
 * bkz. docs/KURULUM.md) sistem bu receiver'i cagirir. Device Owner yetkisi
 * sayesinde DeviceOwnerManager, calisma zamani izinlerini (mikrofon, kamera,
 * konum) KULLANICIYA TEKRAR TEKRAR SORMADAN, tek seferlik ve kalici olarak
 * verebilir - mevcut uygulamadaki "izin surekli soruluyor" sorununun
 * koku budur.
 */
class ChildDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        DeviceOwnerManager.onDeviceOwnerReady(context)
    }

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)
        DeviceOwnerManager.onDeviceOwnerReady(context)
        // Provisioning tamamlaninca cihazi hemen ailesine eslestirme ekranina yonlendir
        BootReceiver.ensureServicesRunning(context)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        // Device Admin devre disi birakilmaya calisiliyor: ebeveyne haber ver.
        // Gercek Device Owner modunda bu normal yollarla yapilamaz (bkz. DeviceOwnerManager).
    }
}

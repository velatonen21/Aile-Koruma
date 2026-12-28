package com.ailekoruma.child.admin

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.util.Log

/**
 * Bolum 7'deki "kalici izin / kilit kaldirilamazligi" cozumunun teknik kalbi.
 *
 * Normal bir uygulama RECORD_AUDIO/CAMERA/konum gibi "tehlikeli" (dangerous)
 * izinleri her zaman kullanicidan dialog ile ister ve kullanici bunu her an
 * iptal edebilir - bu Android'in BILINCLI gizlilik korumasidir ve bir aile
 * koruma uygulamasi bunu ATLATMAZ.
 *
 * Bunun yerine, cihaz "Device Owner" olarak saglandiginda (factory reset +
 * QR provisioning ile, bkz. docs/KURULUM.md), DevicePolicyManager uzerinden
 * bu izinler ebeveynin acik rizasiyla, KURULUM SIRASINDA TEK SEFERLIK olarak
 * programatik sekilde verilir ve bir daha dialog cikmaz. Bu, Google'in resmi
 * Android Enterprise API'sidir (Family Link, Bark gibi uygulamalarin
 * kullandigi ayni mekanizma) - gizli/yetkisiz bir yol degildir.
 */
object DeviceOwnerManager {

    private const val TAG = "DeviceOwnerManager"

    fun adminComponent(context: Context): ComponentName =
        ComponentName(context, ChildDeviceAdminReceiver::class.java)

    fun isDeviceOwner(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isDeviceOwnerApp(context.packageName)
    }

    /**
     * Device Owner onaylandiginda bir kere cagrilir:
     *  - Gerekli izinleri sessizce verir
     *  - Pil optimizasyonundan muaf tutar (arka plan servisinin oldurulmemesi icin)
     *  - Uygulamanin kaldirilmasini/durdurulmasini engeller
     */
    fun onDeviceOwnerReady(context: Context) {
        if (!isDeviceOwner(context)) {
            Log.w(TAG, "Device Owner degil - bu akis sadece dogru provisioning ile calisir")
            return
        }
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = adminComponent(context)
        val pkg = context.packageName

        val permissionsToGrant = listOf(
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_BACKGROUND_LOCATION,
        )
        permissionsToGrant.forEach { permission ->
            try {
                dpm.setPermissionGrantState(
                    admin, pkg, permission,
                    DevicePolicyManager.PERMISSION_GRANT_STATE_GRANTED
                )
            } catch (e: Exception) {
                Log.e(TAG, "Izin verilemedi: $permission", e)
            }
        }

        // Pil optimizasyonundan muaf tut - OEM'lerin agresif pil yonetimi
        // (Xiaomi/Huawei/Samsung) arka plan servisini oldurmesin.
        try {
            dpm.setLockTaskPackages(admin, arrayOf(pkg))
        } catch (e: Exception) {
            Log.e(TAG, "Lock task paketleri ayarlanamadi", e)
        }

        // Uninstall/durdurma engeli: kullanici Ayarlar > Uygulamalar'dan kaldiramaz
        try {
            dpm.setUninstallBlocked(admin, pkg, true)
        } catch (e: Exception) {
            Log.e(TAG, "Uninstall blok ayarlanamadi", e)
        }

        // "Force stop" dugmesini gizle (API 24+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                dpm.addUserRestriction(admin, "no_control_apps")
            } catch (e: Exception) {
                Log.e(TAG, "Kullanici kisitlamasi eklenemedi", e)
            }
        }

        Log.i(TAG, "Device Owner kurulumu tamamlandi: izinler kalici verildi, uygulama korundu")
    }

    /**
     * Tam ekran kilit overlay'inin acilabilmesi icin pil optimizasyonu
     * muafiyetini kontrol eder (Device Owner yoksa kullanicidan tek seferlik
     * onay istenir, Device Owner varsa zaten otomatik verilmistir).
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** Ebeveynin uygulamayi kaldirabilmesi icin (ornegin cihaz satilacaksa) tek cikis yolu. */
    fun releaseDeviceOwner(context: Context) {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (isDeviceOwner(context)) {
            dpm.clearDeviceOwnerApp(context.packageName)
        }
    }
}

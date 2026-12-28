package com.ailekoruma.child.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ailekoruma.child.sync.StateApplier
import com.ailekoruma.child.sync.SyncWorker

/**
 * Cihaz her acildiginda cagrilir. Mevcut uygulamadaki "bir sure kilit
 * islevsiz kaliyor, cihazdan izin vermem gerekiyor" sikayetinin bir diger
 * kok nedeni, servislerin reboot sonrasi hic baslamamasidir. Burada:
 *  1) Son bilinen durumu (fail-safe) ANINDA tekrar uygulariz - cihaz acilir
 *     acilmaz kilit yeniden devreye girer, ag beklemez.
 *  2) Periyodik senkron worker'i yeniden kurariz.
 *  3) Ag geldiginde guncel durumu sunucudan dogrulariz.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ensureServicesRunning(context)
        }
    }

    companion object {
        fun ensureServicesRunning(context: Context) {
            StateApplier.applyLastKnownStateImmediately(context)
            SyncWorker.schedulePeriodic(context)
            SyncWorker.runOnce(context) // ag varsa en guncel durumu hemen dogrula
        }
    }
}

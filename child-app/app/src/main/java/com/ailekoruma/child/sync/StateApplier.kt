package com.ailekoruma.child.sync

import android.content.Context
import android.content.Intent
import android.util.Log
import com.ailekoruma.child.lock.LockForegroundService
import com.ailekoruma.child.screentime.ScreenTimeManager

/**
 * Sunucudan gelen DeviceState'i cihaza FIILEN uygulayan tek nokta.
 * Hem ChildFcmService (anlik push) hem de SyncWorker (periyodik yedek)
 * BU SINIFI cagirir - iki yol da ayni, tutarli sonuca varir, bu yuzden
 * "kilit bazen uygulanmiyor" gibi bir tutarsizlik olusmaz.
 */
object StateApplier {
    private const val TAG = "StateApplier"
    private var lastAppliedUpdatedAt = 0L

    @Synchronized
    fun apply(context: Context, state: DeviceState) {
        // Eski/gecikmeli bir mesaj, daha yeni uygulanmis bir durumu geri almasin.
        if (state.updatedAt < lastAppliedUpdatedAt) {
            Log.d(TAG, "Daha eski durum atlandi (updatedAt=${state.updatedAt})")
            return
        }
        lastAppliedUpdatedAt = state.updatedAt

        if (state.locked) {
            LockForegroundService.lock(context, state.lockReason ?: "Ebeveyn tarafindan kilitlendi")
        } else {
            LockForegroundService.unlock(context)
        }

        ScreenTimeManager.applyLimits(context, state.screenTimeLimits)

        // Son uygulanan durumu yerelde de sakla: ag kesilirse (fail-safe)
        // cihaz BU degeri korur, kendiliginden varsayilana donmez.
        LocalStateStore.save(context, state)
    }

    /** Uygulama/cihaz yeniden baslatildiginda, aga erisilemese bile son bilinen durumu uygular. */
    fun applyLastKnownStateImmediately(context: Context) {
        LocalStateStore.load(context)?.let { apply(context, it) }
    }
}

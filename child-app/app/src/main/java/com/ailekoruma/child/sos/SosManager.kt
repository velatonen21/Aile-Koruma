package com.ailekoruma.child.sos

import android.content.Context
import com.ailekoruma.child.livesession.LiveSessionService
import com.ailekoruma.child.location.LocationForegroundService

/**
 * Cocuk, ana ekrandaki SOS butonuna bastiginda cagrilir (acil durum modu,
 * Bolum 3). Tetiklendiginde: 1) 60 saniyelik ses+konum kaydi baslar, 2)
 * ebeveyne ve isteğe bagli acil durum kisilerine anlik bildirim gider.
 * Bu modul HER ZAMAN cocugun kendi, bilincli eylemiyle baslar - arka planda
 * surekli dinleme yapmaz.
 */
object SosManager {
    fun trigger(context: Context) {
        LiveSessionService.start(context, mode = "audio", durationSeconds = 60)
        LocationForegroundService.reportOnce(context)
        // TODO: backend'e POST /devices/:id/sos ile anlik "acil durum" bildirimi gonder
        // (push bildirimi + varsa SMS/e-posta ile ebeveyn ve acil durum kisilerine ulasir).
    }
}

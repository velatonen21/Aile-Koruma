package com.ailekoruma.child.lock

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.ailekoruma.child.databinding.ActivityLockOverlayBinding

/**
 * Tam ekran kilit arayuzu. showWhenLocked + excludeFromRecents ile diger
 * uygulamalarin ustune gelir; geri tusu (onBackPressed override) ve
 * Recents'ten kapatma devre disi birakilir. Gercek dunyada "Lock Task
 * Mode" (startLockTask) ile Device Owner sayesinde daha da saglamlastirilir.
 */
class LockOverlayActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLockOverlayBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLockOverlayBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val reason = intent.getStringExtra(EXTRA_REASON) ?: "Ebeveyn tarafindan kilitlendi"
        binding.reasonText.text = reason

        instance = this
        // Device Owner API'si ile pekistirilmis kilit modu (bkz. DeviceOwnerManager)
        runCatching { startLockTask() }
    }

    override fun onBackPressed() {
        // Kilitliyken geri tusu devre disi - kullanici bu ekrandan cikamaz
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) instance = null
    }

    companion object {
        const val EXTRA_REASON = "extra_reason"
        private var instance: LockOverlayActivity? = null

        /** Sunucudan "unlock" geldiginde LockForegroundService bunu cagirir. */
        fun dismiss() {
            instance?.let {
                runCatching { it.stopLockTask() }
                it.finish()
            }
        }
    }
}

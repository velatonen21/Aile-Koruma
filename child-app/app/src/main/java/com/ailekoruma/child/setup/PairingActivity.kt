package com.ailekoruma.child.setup

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.ailekoruma.child.admin.DeviceOwnerManager
import com.ailekoruma.child.databinding.ActivityPairingBinding
import com.ailekoruma.child.sync.ApiClient
import com.ailekoruma.child.sync.SyncWorker
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Kurulum ekrani: Device Owner provisioning (bkz. docs/KURULUM.md) sonrasi
 * otomatik acilir. Ebeveynin uygulamasindan aldigi 6 haneli eslestirme
 * kodunu buraya girerek cihazi ailesine baglar.
 */
class PairingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPairingBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPairingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.deviceOwnerStatus.text = if (DeviceOwnerManager.isDeviceOwner(this)) {
            "✅ Cihaz Sahibi modu aktif - izinler kalici verilecek"
        } else {
            "⚠️ Cihaz Sahibi modu AKTIF DEGIL - lutfen docs/KURULUM.md'deki QR provisioning adimini uygulayin"
        }

        binding.pairButton.setOnClickListener {
            val code = binding.codeInput.text.toString().trim()
            if (code.length != 6) {
                binding.statusText.text = "Lutfen 6 haneli kodu girin"
                return@setOnClickListener
            }
            pair(code)
        }
    }

    private fun pair(code: String) {
        binding.statusText.text = "Baglaniyor..."
        lifecycleScope.launch {
            val fcmToken = withContext(Dispatchers.IO) {
                runCatching { com.google.android.gms.tasks.Tasks.await(FirebaseMessaging.getInstance().token) }
                    .getOrNull() ?: ""
            }
            val success = withContext(Dispatchers.IO) {
                ApiClient.completePairing(this@PairingActivity, code, fcmToken, android.os.Build.MODEL)
            }
            if (success) {
                DeviceOwnerManager.onDeviceOwnerReady(this@PairingActivity)
                SyncWorker.schedulePeriodic(this@PairingActivity)
                SyncWorker.runOnce(this@PairingActivity)
                binding.statusText.text = "Basarili! Cihaz ailenize baglandi."
            } else {
                binding.statusText.text = "Kod gecersiz veya suresi dolmus. Ebeveyn uygulamasindan yeni kod alin."
            }
        }
    }
}

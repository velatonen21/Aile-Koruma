package com.ailekoruma.parent.dashboard

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.ailekoruma.parent.databinding.ActivityScreenTimeBinding
import com.ailekoruma.parent.network.ParentApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Basit ekran suresi formu: paket adi + dakika limiti girilir. Gercek
 * urunde bu liste, cihazda kurulu uygulamalarin adlarini/ikonlarini
 * gosteren bir secici ile degistirilebilir.
 */
class ScreenTimeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityScreenTimeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScreenTimeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val deviceId = intent.getStringExtra("deviceId") ?: return finish()

        binding.saveButton.setOnClickListener {
            val pkg = binding.packageInput.text.toString().trim()
            val minutes = binding.minutesInput.text.toString().toIntOrNull()
            if (pkg.isEmpty() || minutes == null) {
                binding.statusText.text = "Paket adi ve dakika girin (orn: com.instagram.android, 60)"
                return@setOnClickListener
            }
            lifecycleScope.launch {
                withContext(Dispatchers.IO) {
                    ParentApiClient.setScreenTime(this@ScreenTimeActivity, deviceId, mapOf(pkg to minutes))
                }
                binding.statusText.text = "Limit gonderildi, cihaza aninda uygulanacak"
            }
        }
    }
}

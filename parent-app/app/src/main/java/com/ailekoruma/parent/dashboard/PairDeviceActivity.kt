package com.ailekoruma.parent.dashboard

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.ailekoruma.parent.databinding.ActivityPairDeviceBinding
import com.ailekoruma.parent.network.ParentApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ebeveyn burada 10 dakika gecerli bir eslestirme kodu uretir; bu kodu
 * cocugun cihazindaki Aile Koruma uygulamasina (PairingActivity) girer.
 */
class PairDeviceActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPairDeviceBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPairDeviceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.generateButton.setOnClickListener { generateCode() }
        generateCode()
    }

    private fun generateCode() {
        binding.codeText.text = "..."
        lifecycleScope.launch {
            val code = withContext(Dispatchers.IO) { ParentApiClient.startPairing(this@PairDeviceActivity) }
            binding.codeText.text = code ?: "Hata olustu"
        }
    }
}

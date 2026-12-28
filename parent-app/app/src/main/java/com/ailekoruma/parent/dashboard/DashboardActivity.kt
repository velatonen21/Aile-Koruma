package com.ailekoruma.parent.dashboard

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.ailekoruma.parent.databinding.ActivityDashboardBinding
import com.ailekoruma.parent.model.Device
import com.ailekoruma.parent.network.ParentApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Cihaz listesi + anlik kontroller. Pull-to-refresh ve her 20 saniyede bir
 * otomatik yenileme ile durumu gosterir (sunucu zaten otoriter kaynak -
 * burasi sadece okuma/gosterim yapar, karar vermez).
 */
class DashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDashboardBinding
    private lateinit var adapter: DeviceAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = DeviceAdapter(
            emptyList(),
            onLock = { device -> sendCommand { ParentApiClient.lock(this, device.id, "Ebeveyn tarafindan kilitlendi") } },
            onUnlock = { device -> sendCommand { ParentApiClient.unlock(this, device.id) } },
            onScreenTime = { device ->
                startActivity(Intent(this, ScreenTimeActivity::class.java).putExtra("deviceId", device.id))
            },
            onLiveAudio = { device -> sendCommand { ParentApiClient.startLiveSession(this, device.id, "audio") } },
        )
        binding.deviceList.layoutManager = LinearLayoutManager(this)
        binding.deviceList.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener { loadDevices() }
        binding.addDeviceButton.setOnClickListener {
            startActivity(Intent(this, PairDeviceActivity::class.java))
        }

        loadDevices()
    }

    override fun onResume() {
        super.onResume()
        loadDevices()
    }

    private fun sendCommand(action: suspend () -> Unit) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { action() }
            loadDevices()
        }
    }

    private fun loadDevices() {
        binding.swipeRefresh.isRefreshing = true
        lifecycleScope.launch {
            val devices: List<Device> = withContext(Dispatchers.IO) { ParentApiClient.listDevices(this@DashboardActivity) }
            adapter.update(devices)
            binding.emptyState.visibility = if (devices.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
            binding.swipeRefresh.isRefreshing = false
        }
    }
}

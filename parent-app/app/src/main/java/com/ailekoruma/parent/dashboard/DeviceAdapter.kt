package com.ailekoruma.parent.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.ailekoruma.parent.databinding.ItemDeviceBinding
import com.ailekoruma.parent.model.Device

class DeviceAdapter(
    private var devices: List<Device>,
    private val onLock: (Device) -> Unit,
    private val onUnlock: (Device) -> Unit,
    private val onScreenTime: (Device) -> Unit,
    private val onLiveAudio: (Device) -> Unit,
) : RecyclerView.Adapter<DeviceAdapter.VH>() {

    inner class VH(val binding: ItemDeviceBinding) : RecyclerView.ViewHolder(binding.root)

    fun update(newDevices: List<Device>) {
        devices = newDevices
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemDeviceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val device = devices[position]
        holder.binding.deviceName.text = device.deviceModel
        holder.binding.deviceStatus.text = if (device.state.locked) {
            "🔒 Kilitli: ${device.state.lockReason ?: ""}"
        } else {
            "✅ Acik"
        }
        holder.binding.lockButton.text = if (device.state.locked) "Kilidi Ac" else "Kilitle"
        holder.binding.lockButton.setOnClickListener {
            if (device.state.locked) onUnlock(device) else onLock(device)
        }
        holder.binding.screenTimeButton.setOnClickListener { onScreenTime(device) }
        holder.binding.liveAudioButton.setOnClickListener { onLiveAudio(device) }
    }

    override fun getItemCount() = devices.size
}

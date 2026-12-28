package com.ailekoruma.child.sync

/**
 * Sunucudaki devices/{id}.state dokumaninin birebir karsiligi.
 * Bu SINIF TEK GERCEK KAYNAGIdir - cihaz kendi basina "locked" degerini
 * degistirmez, sadece bu nesneyi sunucudan okuyup UYGULAR.
 */
data class DeviceState(
    val locked: Boolean = false,
    val lockReason: String? = null,
    val screenTimeLimits: Map<String, Int> = emptyMap(), // paket adi -> dakika
    val geofences: List<Geofence> = emptyList(),
    val updatedAt: Long = 0L,
)

data class Geofence(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float,
)

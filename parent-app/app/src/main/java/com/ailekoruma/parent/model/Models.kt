package com.ailekoruma.parent.model

data class Device(
    val id: String,
    val deviceModel: String,
    val lastSeenAt: Long,
    val state: DeviceState,
)

data class DeviceState(
    val locked: Boolean = false,
    val lockReason: String? = null,
    val screenTimeLimits: Map<String, Int> = emptyMap(),
    val updatedAt: Long = 0L,
)

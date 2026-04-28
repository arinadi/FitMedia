package com.fitmedia.data.model

data class AppSettings(
    val defaultTargetMb: Float = 20f,
    val preferredFormat: OutputFormat = OutputFormat.MP3,
    val autoCleanupEnabled: Boolean = true,
    val autoCleanupHours: Int = 24
)

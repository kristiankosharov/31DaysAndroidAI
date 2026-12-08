package com.task.a31daysandroidai.data.models

/** The facts that decide which on-device models fit. Sizes are decimal GB. */
data class DeviceFacts(
    val name: String,
    val chip: String,
    val android: Int,
    val totalRamGb: Double,
    val freeRamGb: Double,
    val freeStorageGb: Double,
    val lowRam: Boolean,
)

/** What AICore says about Gemini Nano on this phone. */
enum class NanoStatus(val label: String) {
    AVAILABLE("Ready on this phone"),
    DOWNLOADABLE("Supported. AICore will download it on first use"),
    DOWNLOADING("Supported. Downloading now"),
    UNAVAILABLE("Not supported on this phone. Use the cloud"),
}

/** A .litertlm model file, with the decode speed Google measured. */
data class LocalModel(val name: String, val fileGb: Double, val measured: String)

enum class Fit { FITS, TIGHT, NO_ROOM }

data class ModelFit(val model: LocalModel, val fit: Fit)

package com.task.a31daysandroidai.data.repository.device

import com.task.a31daysandroidai.data.models.DeviceFacts
import com.task.a31daysandroidai.data.models.LocalModel
import com.task.a31daysandroidai.data.models.NanoStatus

/** Facts about this phone and its on-device AI. Both calls are main-safe. */
interface DeviceRepository {
    /** The local models we know about, smallest first. */
    val catalogue: List<LocalModel>

    suspend fun readFacts(): DeviceFacts

    /** Only reports what AICore says; never starts a download. */
    suspend fun checkNano(): NanoStatus
}

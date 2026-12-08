package com.task.a31daysandroidai.data.repository.device

import com.task.a31daysandroidai.data.models.DeviceFacts
import com.task.a31daysandroidai.data.models.LocalModel
import com.task.a31daysandroidai.data.models.NanoStatus

class FakeDeviceRepository(
    var facts: DeviceFacts = DeviceFacts("Test phone", "Test chip", 36, 12.0, 6.0, 100.0, lowRam = false),
    var nano: NanoStatus = NanoStatus.UNAVAILABLE,
    override val catalogue: List<LocalModel> = listOf(
        LocalModel("Gemma 3 1B", 1.0, ""),
        LocalModel("Gemma 4 E4B", 3.65, ""),
    ),
) : DeviceRepository {
    var nanoChecks = 0

    override suspend fun readFacts() = facts

    override suspend fun checkNano(): NanoStatus {
        nanoChecks++
        return nano
    }
}

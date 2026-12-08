package com.task.a31daysandroidai.domain.usecase.device

import com.task.a31daysandroidai.data.models.NanoStatus
import com.task.a31daysandroidai.data.repository.device.DeviceRepository

class CheckNanoUseCase(
    private val repository: DeviceRepository,
) {
    suspend operator fun invoke(): NanoStatus = repository.checkNano()
}

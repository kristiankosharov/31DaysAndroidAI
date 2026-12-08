package com.task.a31daysandroidai.domain.usecase.device

import com.task.a31daysandroidai.data.models.DeviceFacts
import com.task.a31daysandroidai.data.repository.device.DeviceRepository

class ReadDeviceFactsUseCase(
    private val repository: DeviceRepository,
) {
    suspend operator fun invoke(): DeviceFacts = repository.readFacts()
}

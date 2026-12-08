package com.task.a31daysandroidai.domain.usecase.device

import com.task.a31daysandroidai.data.models.DeviceFacts
import com.task.a31daysandroidai.data.models.Fit
import com.task.a31daysandroidai.data.models.LocalModel
import com.task.a31daysandroidai.data.models.ModelFit
import com.task.a31daysandroidai.data.repository.device.DeviceRepository

/** Rates every catalogue model as Fits, Tight or No room on [DeviceFacts]. Pure math, no model is loaded. */
class RateModelsUseCase(
    private val repository: DeviceRepository,
) {
    operator fun invoke(device: DeviceFacts): List<ModelFit> =
        repository.catalogue.map { ModelFit(it, fitOf(it, device)) }

    /** Rule of thumb: weights + KV cache + engine ≈ 1.3 × file; one app should stay within about a third of RAM. */
    fun fitOf(model: LocalModel, device: DeviceFacts): Fit {
        if (model.fileGb * 1.2 > device.freeStorageGb) return Fit.NO_ROOM
        val needGb = model.fileGb * 1.3
        return when {
            device.lowRam -> Fit.NO_ROOM
            needGb <= device.totalRamGb * 0.35 -> Fit.FITS
            needGb <= device.totalRamGb * 0.5 -> Fit.TIGHT
            else -> Fit.NO_ROOM
        }
    }
}

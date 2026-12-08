package com.task.a31daysandroidai.ui.device

import com.task.a31daysandroidai.data.models.DeviceFacts
import com.task.a31daysandroidai.data.models.Fit
import com.task.a31daysandroidai.data.models.LocalModel
import com.task.a31daysandroidai.data.models.ModelFit
import com.task.a31daysandroidai.data.models.NanoStatus

data class DeviceUiState(
    /** null while the facts are being read. */
    val facts: DeviceFacts? = null,
    /** null while checkNano runs. */
    val nano: NanoStatus? = null,
    val models: List<ModelFit> = emptyList(),
) {
    val isCheckingNano: Boolean get() = nano == null

    /** The largest catalogue model that comfortably fits, or null if none does. */
    val biggestFit: LocalModel?
        get() = models.filter { it.fit == Fit.FITS }.maxByOrNull { it.model.fileGb }?.model
}

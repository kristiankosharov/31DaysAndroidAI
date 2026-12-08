package com.task.a31daysandroidai.domain.usecase.device

import com.task.a31daysandroidai.data.models.DeviceFacts
import com.task.a31daysandroidai.data.models.Fit
import com.task.a31daysandroidai.data.models.LocalModel
import com.task.a31daysandroidai.data.repository.device.FakeDeviceRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class RateModelsUseCaseTest {

    private val rateModels = RateModelsUseCase(FakeDeviceRepository())

    private fun device(ramGb: Double, storageGb: Double = 100.0, lowRam: Boolean = false) =
        DeviceFacts("Test", "Chip", 36, ramGb, ramGb / 2, storageGb, lowRam)

    private val gemma1b = LocalModel("Gemma 3 1B", 1.0, "")
    private val e4b = LocalModel("Gemma 4 E4B", 3.65, "")

    @Test
    fun `small model fits a 12 GB phone, big one is tight`() {
        assertEquals(Fit.FITS, rateModels.fitOf(gemma1b, device(12.0)))
        // 3.65 × 1.3 = 4.75 GB: above 35% of 12 (4.2) but within 50% (6).
        assertEquals(Fit.TIGHT, rateModels.fitOf(e4b, device(12.0)))
    }

    @Test
    fun `big model has no room on a 4 GB phone`() {
        assertEquals(Fit.NO_ROOM, rateModels.fitOf(e4b, device(4.0)))
    }

    @Test
    fun `not enough storage means no room whatever the RAM`() {
        assertEquals(Fit.NO_ROOM, rateModels.fitOf(gemma1b, device(16.0, storageGb = 1.0)))
    }

    @Test
    fun `low RAM flag means no room`() {
        assertEquals(Fit.NO_ROOM, rateModels.fitOf(gemma1b, device(16.0, lowRam = true)))
    }

    @Test
    fun `rates every catalogue model in order`() {
        val fits = rateModels(device(12.0)).map { it.model.name to it.fit }
        assertEquals(listOf("Gemma 3 1B" to Fit.FITS, "Gemma 4 E4B" to Fit.TIGHT), fits)
    }
}

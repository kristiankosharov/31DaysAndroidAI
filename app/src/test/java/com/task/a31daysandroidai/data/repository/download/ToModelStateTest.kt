package com.task.a31daysandroidai.data.repository.download

import androidx.work.Data
import androidx.work.WorkInfo
import androidx.work.workDataOf
import com.task.a31daysandroidai.data.models.GEMMA3_1B
import com.task.a31daysandroidai.data.models.GEMMA4_E2B
import com.task.a31daysandroidai.data.models.ModelState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class ToModelStateTest {

    private fun info(state: WorkInfo.State, progress: Data = Data.EMPTY, output: Data = Data.EMPTY) =
        WorkInfo(UUID.randomUUID(), state, emptySet(), output, progress)

    @Test
    fun `the checked file wins over any work state`() {
        assertEquals(ModelState.Ready, toModelState(GEMMA3_1B, fileExists = true, info = info(WorkInfo.State.RUNNING)))
    }

    @Test
    fun `no work and no file is not downloaded`() {
        assertEquals(ModelState.NotDownloaded, toModelState(GEMMA3_1B, fileExists = false, info = null))
    }

    @Test
    fun `enqueued is waiting`() {
        assertEquals(ModelState.Waiting, toModelState(GEMMA3_1B, false, info(WorkInfo.State.ENQUEUED)))
    }

    @Test
    fun `running reports megabytes`() {
        val state = toModelState(GEMMA3_1B, false, info(WorkInfo.State.RUNNING, progress = workDataOf("done" to 312_500_000L)))
        assertEquals(ModelState.Downloading(312, 584), state)
    }

    @Test
    fun `the total comes from the model being downloaded`() {
        val state = toModelState(GEMMA4_E2B, false, info(WorkInfo.State.RUNNING, progress = workDataOf("done" to 1_000_000_000L)))
        assertEquals(ModelState.Downloading(1000, 2588), state)
    }

    @Test
    fun `running in the checking stage is checking`() {
        assertEquals(ModelState.Checking, toModelState(GEMMA3_1B, false, info(WorkInfo.State.RUNNING, progress = workDataOf("stage" to "checking"))))
    }

    @Test
    fun `failed carries the reason`() {
        val state = toModelState(GEMMA3_1B, false, info(WorkInfo.State.FAILED, output = workDataOf("error" to "The file was damaged. Try again.")))
        assertEquals(ModelState.Failed("The file was damaged. Try again."), state)
    }

    @Test
    fun `cancelled is not downloaded`() {
        assertEquals(ModelState.NotDownloaded, toModelState(GEMMA3_1B, false, info(WorkInfo.State.CANCELLED)))
    }
}

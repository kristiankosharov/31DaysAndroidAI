package com.task.a31daysandroidai.domain.usecase.summary

import com.task.a31daysandroidai.data.models.NanoException
import com.task.a31daysandroidai.data.models.SummaryPart
import com.task.a31daysandroidai.data.repository.summary.FakeCloudSummaryRepository
import com.task.a31daysandroidai.data.repository.summary.FakeOnDeviceSummaryRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SummarizeOnDeviceUseCaseTest {

    private val nano = FakeOnDeviceSummaryRepository()
    private val cloud = FakeCloudSummaryRepository()
    private val summarize = SummarizeOnDeviceUseCase(nano, SummarizeInCloudUseCase(cloud))

    @Test
    fun `streams Nano pieces under the on-device label`() = runTest {
        assertEquals(
            listOf(
                SummaryPart.Source("On this phone · Gemini Nano", onDevice = true),
                SummaryPart.Piece("* On"),
                SummaryPart.Piece("-device"),
            ),
            summarize("text", cloudAllowed = true).toList(),
        )
        assertTrue(cloud.texts.isEmpty())
    }

    @Test
    fun `Nano failure with a reason resets and falls back to the cloud`() = runTest {
        nano.failWith = NanoException("Gemini Nano was busy")

        val parts = summarize("text", cloudAllowed = true).toList()

        assertEquals(
            listOf(
                SummaryPart.Source("On this phone · Gemini Nano", onDevice = true),
                SummaryPart.Piece("* On"),
                SummaryPart.Piece("-device"),
                SummaryPart.Reset,
                SummaryPart.Source("Cloud · Gemini Nano was busy", onDevice = false),
                SummaryPart.Piece("* Cloud"),
            ),
            parts,
        )
    }

    @Test
    fun `no fallback when the cloud is off`() = runTest {
        val error = NanoException("Gemini Nano was busy")
        nano.failWith = error
        assertThrows(error) { summarize("text", cloudAllowed = false).toList() }
        assertTrue(cloud.texts.isEmpty())
    }

    @Test
    fun `no fallback when the text must stay on the phone`() = runTest {
        val error = NanoException(fallbackReason = null)
        nano.failWith = error
        assertThrows(error) { summarize("text", cloudAllowed = true).toList() }
        assertTrue(cloud.texts.isEmpty())
    }

    private suspend fun assertThrows(expected: Exception, block: suspend () -> Unit) {
        try {
            block()
            fail("expected $expected")
        } catch (e: NanoException) {
            assertSame(expected, e)
        }
    }
}

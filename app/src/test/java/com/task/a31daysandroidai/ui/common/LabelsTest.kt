package com.task.a31daysandroidai.ui.common

import com.task.a31daysandroidai.data.models.Fit
import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.NanoStatus
import com.task.a31daysandroidai.data.models.ReplyStats
import com.task.a31daysandroidai.ui.chat.ChatMessage
import com.task.a31daysandroidai.ui.chat.timingLabel
import com.task.a31daysandroidai.ui.device.Amber
import com.task.a31daysandroidai.ui.device.Green
import com.task.a31daysandroidai.ui.device.Grey
import com.task.a31daysandroidai.ui.device.Red
import com.task.a31daysandroidai.ui.device.fitColor
import com.task.a31daysandroidai.ui.device.fitLabel
import com.task.a31daysandroidai.ui.device.nanoColor
import com.task.a31daysandroidai.ui.localchat.loadedLabel
import com.task.a31daysandroidai.ui.localchat.statsLabel
import com.task.a31daysandroidai.ui.roast.scoreColor
import com.task.a31daysandroidai.ui.summary.SummaryAnswer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import com.task.a31daysandroidai.ui.summary.timingLabel as summaryTiming

/** The small text and colour helpers the screens use. */
class LabelsTest {

    @Test
    fun `device colours and labels follow the fit`() {
        assertEquals(Green, fitColor(Fit.FITS))
        assertEquals(Amber, fitColor(Fit.TIGHT))
        assertEquals(Red, fitColor(Fit.NO_ROOM))
        assertEquals(listOf("Fits", "Tight", "No room"), Fit.entries.map(::fitLabel))
        assertEquals(Green, nanoColor(NanoStatus.AVAILABLE))
        assertEquals(Amber, nanoColor(NanoStatus.DOWNLOADING))
        assertEquals(Amber, nanoColor(NanoStatus.DOWNLOADABLE))
        assertEquals(Grey, nanoColor(NanoStatus.UNAVAILABLE))
        assertEquals(Grey, nanoColor(null))
    }

    @Test
    fun `roast score colour goes red, amber, green`() {
        val low = scoreColor(4)
        val mid = scoreColor(7)
        val high = scoreColor(8)
        assertEquals(low, scoreColor(0))
        assertNotEquals(low, mid)
        assertNotEquals(mid, high)
    }

    @Test
    fun `local chat labels`() {
        assertEquals("Gemma · GPU · loaded in 3,420 ms", loadedLabel(LoadedModel("Gemma", "GPU", 3_420)))
        assertEquals("First token 1,250 ms · ≈ 14 tokens/s", statsLabel(ReplyStats(1_250, 13.6)))
    }

    @Test
    fun `chat timing label`() {
        assertEquals("TTFT: – · Total: …", timingLabel(ChatMessage.Model(1)))
        assertEquals(
            "TTFT: 420 ms · Total: 1.50 s (stopped)",
            timingLabel(ChatMessage.Model(1, timeToFirstToken = 420.milliseconds, totalTime = 1_500.milliseconds, cancelled = true)),
        )
    }

    @Test
    fun `summary timing label`() {
        assertEquals("First words in – · done in …", summaryTiming(SummaryAnswer()))
        assertEquals(
            "First words in 1,200 ms · done in 3,400 ms (cancelled)",
            summaryTiming(SummaryAnswer(firstWordsMs = 1_200, doneMs = 3_400, cancelled = true)),
        )
    }
}

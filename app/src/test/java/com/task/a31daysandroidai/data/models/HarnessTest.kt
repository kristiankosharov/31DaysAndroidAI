package com.task.a31daysandroidai.data.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class HarnessTest {

    private fun run(task: String, ttft: Long?, total: Long, tps: Double?, error: String? = null) =
        RunResult("Device", task, ttft, total, tps, outTokens = 40, error = error, thermal = 2)

    @Test
    fun `pct takes the nearest rank`() {
        val values = listOf(50L, 10L, 40L, 20L, 30L)
        assertEquals(30L, values.pct(0.5))
        assertEquals(50L, values.pct(0.9))
        assertEquals(10L, values.pct(0.0))
        assertNull(emptyList<Long>().pct(0.5))
    }

    @Test
    fun `rows group by task and leave failed runs out of the timings`() {
        val report = EngineReport(
            engine = "Device",
            prepareMs = 3_000,
            runs = listOf(
                run("short", 100, 1_000, 20.0),
                run("short", 300, 3_000, 10.0),
                run("short", 200, 2_000, 30.0),
                run("short", null, 60_000, null, error = "timeout"),
                run("json", null, 5, null, error = "OfflineException"),
            ),
        )

        val (short, json) = report.rows()

        assertEquals(Row("Device", "short", 200, 300, 20.0, 2_000, errors = 1, runs = 4), short)
        assertEquals(Row("Device", "json", null, null, null, null, errors = 1, runs = 1), json)
    }

    @Test
    fun `csv has a line per run and dots for decimals in any language`() {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            val csv = listOf(
                EngineReport("Device · gemma", 1, listOf(run("short", 120, 900, 24.25))),
                EngineReport("Cloud, \"lite\"", 0, listOf(run("short", null, 30, null, error = "timeout"))),
            ).toCsv()

            assertEquals(
                "engine,task,ttft_ms,total_ms,tokens_per_s,out_tokens,error,thermal\n" +
                    "Device,short,120,900,24.3,40,,2\n" +
                    "Device,short,,30,,40,timeout,2",
                csv,
            )
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun `csv quotes a field with a comma or quote`() {
        val csv = listOf(
            EngineReport("x", 0, listOf(RunResult("Cloud, \"lite\"", "t", 1, 2, null, 0, "a,b", 0))),
        ).toCsv()
        assertTrue(csv, csv.endsWith("\"Cloud, \"\"lite\"\"\",t,1,2,,0,\"a,b\",0"))
    }

    @Test
    fun `tasks have unique names`() {
        assertEquals(TASKS.size, TASKS.map { it.name }.toSet().size)
        assertTrue(TASKS.first { it.name == "summary" }.prompt.split(" ").size > 250)
    }
}

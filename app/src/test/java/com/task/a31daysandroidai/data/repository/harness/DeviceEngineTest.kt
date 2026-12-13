package com.task.a31daysandroidai.data.repository.harness

import com.task.a31daysandroidai.data.models.GREEDY_SAMPLING
import com.task.a31daysandroidai.data.models.HARNESS_INSTRUCTION
import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.MAX_REPLY_TOKENS
import com.task.a31daysandroidai.data.models.Where
import com.task.a31daysandroidai.data.repository.localchat.FakeLocalLlmRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class DeviceEngineTest {

    private val llm = FakeLocalLlmRepository(model = LoadedModel("Gemma", "CPU", 1_000))
    private val file = File("/data/no_backup/gemma3-1b-it-int4.litertlm")
    private val engine = DeviceEngine(llm, file)

    @Test
    fun `the name gains the backend once the model is loaded`() = runTest {
        assertEquals("Device · gemma3-1b-it-int4", engine.name)
        assertEquals(Where.DEVICE, engine.where)

        engine.prepare()

        assertEquals(listOf<File?>(file), llm.loadedFiles)
        assertEquals("Device · gemma3-1b-it-int4 (CPU)", engine.name)
    }

    @Test
    fun `every prompt starts a fresh greedy chat`() = runTest {
        engine.prepare()

        assertEquals("Hello there", engine.generate("a").toList().joinToString(""))
        engine.generate("b").toList()

        assertEquals(List(2) { GREEDY_SAMPLING to HARNESS_INSTRUCTION }, llm.chatSettings)
        assertEquals(listOf("a", "b"), llm.sent)
    }

    @Test
    fun `a reply stops at the same limit as the cloud`() = runTest {
        llm.pieces = List(1_000) { "abcd" } // 4 000 characters ≈ 1 000 tokens
        engine.prepare()

        val reply = engine.generate("long").toList().joinToString("")

        assertEquals(MAX_REPLY_TOKENS * 4, reply.length)
    }

    @Test
    fun `close frees the model`() {
        engine.close()
        assertEquals(1, llm.closes)
    }

    @Test
    fun `limitChars cuts the last piece and stops`() = runTest {
        assertEquals(listOf("abc", "de"), flowOf("abc", "defg", "hij").limitChars(5).toList())
        assertEquals(listOf("ab"), flowOf("ab").limitChars(5).toList())
    }
}

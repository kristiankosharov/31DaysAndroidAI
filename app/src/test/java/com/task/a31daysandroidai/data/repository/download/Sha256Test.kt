package com.task.a31daysandroidai.data.repository.download

import com.task.a31daysandroidai.data.models.GEMMA3_1B
import com.task.a31daysandroidai.data.models.GEMMA4_E2B
import com.task.a31daysandroidai.data.models.MODELS
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Sha256Test {

    private fun tempFile(bytes: ByteArray) = File.createTempFile("sha", ".bin").apply {
        deleteOnExit()
        writeBytes(bytes)
    }

    @Test
    fun `hashes like shasum -a 256`() = runTest {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            sha256(tempFile("abc".toByteArray())),
        )
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            sha256(tempFile(ByteArray(0))),
        )
    }

    @Test
    fun `hashes files bigger than its 1 MB buffer`() = runTest {
        val bytes = ByteArray(2_500_000) { (it % 251).toByte() }
        val whole = sha256(tempFile(bytes))
        bytes[2_400_000] = 0x7f
        assertNotEquals(whole, sha256(tempFile(bytes))) // one byte past the first buffers changes it
    }

    @Test
    fun `every model has a 64-character hash, its own file and its own work name`() {
        MODELS.forEach { assertTrue(it.name, Regex("[0-9a-f]{64}").matches(it.sha256)) }
        assertEquals(MODELS.size, MODELS.map { it.fileName }.toSet().size)
        assertEquals("model-download-gemma-4-E2B-it.litertlm", GEMMA4_E2B.workName)
        assertEquals(584, GEMMA3_1B.sizeMb)
    }

    @Test
    fun `start without replace keeps an existing download`() {
        val repository = FakeModelDownloadRepository()
        repository.start(GEMMA3_1B, wifiOnly = true)
        assertEquals(listOf(FakeModelDownloadRepository.Start(GEMMA3_1B, true, false)), repository.starts)
    }
}

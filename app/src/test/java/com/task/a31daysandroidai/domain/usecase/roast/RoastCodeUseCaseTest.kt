package com.task.a31daysandroidai.domain.usecase.roast

import com.task.a31daysandroidai.data.models.Style
import com.task.a31daysandroidai.data.repository.roast.FakeRoastRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RoastCodeUseCaseTest {

    @Test
    fun `drops trailing blank lines and streams the reply`() = runTest {
        val repository = FakeRoastRepository(pieces = listOf("a", "b"))

        val reply = RoastCodeUseCase(repository)("val x = 1\n\n  \n", Style.PERSONA).toList()

        assertEquals(listOf("a", "b"), reply)
        assertEquals(listOf("val x = 1" to Style.PERSONA), repository.requests)
    }
}

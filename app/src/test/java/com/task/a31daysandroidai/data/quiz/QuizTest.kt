package com.task.a31daysandroidai.data.quiz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizTest {

    private val json = """
        {"questions": [
          {"question": "Capital of France?", "options": ["Paris", "Rome", "Oslo", "Bern"],
           "answer": 0, "explanation": "Paris is the capital.", "level": "easy"},
          {"question": "2 + 2?", "options": ["3", "4", "5", "22"],
           "answer": 1, "explanation": "Basic sums.", "level": "medium"}
        ]}
    """.trimIndent()

    @Test
    fun `parses every question with its options and answer`() {
        val questions = parseQuiz(json)

        assertEquals(2, questions.size)
        assertEquals(Question("Capital of France?", listOf("Paris", "Rome", "Oslo", "Bern"), 0, "Paris is the capital.", "easy"), questions[0])
        assertEquals("4", questions[1].correctOption)
        assertEquals("medium", questions[1].level)
    }

    @Test
    fun `an empty list parses to no questions`() {
        assertTrue(parseQuiz("""{"questions": []}""").isEmpty())
    }

    @Test
    fun `the prompts ask for what the parser expects`() {
        assertTrue(quizMaster.contains("12 multiple-choice questions"))
        assertTrue(hintMaster.contains("Never name"))
    }
}

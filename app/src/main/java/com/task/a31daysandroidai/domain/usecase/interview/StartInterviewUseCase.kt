package com.task.a31daysandroidai.domain.usecase.interview

import com.task.a31daysandroidai.data.interview.Memory
import com.task.a31daysandroidai.data.repository.interview.InterviewReply
import com.task.a31daysandroidai.data.repository.interview.InterviewRepository

class StartInterviewUseCase(
    private val repository: InterviewRepository,
) {
    /** Starts a fresh interview and returns the first question. Safe to call again to retry. */
    suspend operator fun invoke(topic: String, level: String): InterviewReply {
        repository.start(topic, level)
        val reply = repository.ask(OPENING, Memory.FULL)
        repository.remember(OPENING, reply) // only after a successful reply
        return reply
    }

    private companion object {
        const val OPENING = "I'm ready. Ask question 1."
    }
}

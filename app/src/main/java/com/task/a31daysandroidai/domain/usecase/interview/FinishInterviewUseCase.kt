package com.task.a31daysandroidai.domain.usecase.interview

import com.task.a31daysandroidai.data.interview.InterviewResult
import com.task.a31daysandroidai.data.interview.Memory
import com.task.a31daysandroidai.data.interview.TOTAL_QUESTIONS
import com.task.a31daysandroidai.data.interview.parseScorecard
import com.task.a31daysandroidai.data.logging.AiLog
import com.task.a31daysandroidai.data.repository.interview.InterviewRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** The same final answer scored twice: once with the whole interview, once with only the last 3 turns. */
data class FinalScorecards(val full: InterviewResult, val lastThree: InterviewResult)

class FinishInterviewUseCase(
    private val repository: InterviewRepository,
) {
    /** Sends the last answer with both memories in parallel. Neither reply is remembered. */
    suspend operator fun invoke(answer: String): FinalScorecards {
        val message = answerMessage(TOTAL_QUESTIONS, answer)
        AiLog.step(SOURCE, "Final answer: asking with FULL and LAST_3 memory (history size ${repository.historySize})")
        return coroutineScope {
            val full = async { score(message, Memory.FULL) }
            val lastThree = async { score(message, Memory.LAST_3) }
            FinalScorecards(full.await(), lastThree.await())
        }
    }

    private suspend fun score(message: String, memory: Memory): InterviewResult {
        val reply = repository.ask(message, memory)
        val scorecard = parseScorecard(reply.text)
        if (scorecard == null) AiLog.step("$SOURCE/$memory", "Scorecard labels missing, showing the plain reply")
        return InterviewResult(reply.text, scorecard, reply.usage)
    }

    private companion object {
        const val SOURCE = "Interview"
    }
}

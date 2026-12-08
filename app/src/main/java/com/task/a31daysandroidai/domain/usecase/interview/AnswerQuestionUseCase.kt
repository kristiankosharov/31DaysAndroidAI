package com.task.a31daysandroidai.domain.usecase.interview

import com.task.a31daysandroidai.data.interview.Memory
import com.task.a31daysandroidai.data.interview.TOTAL_QUESTIONS
import com.task.a31daysandroidai.data.repository.interview.InterviewReply
import com.task.a31daysandroidai.data.repository.interview.InterviewRepository

class AnswerQuestionUseCase(
    private val repository: InterviewRepository,
) {
    /**
     * Sends answer [number] (1 until [TOTAL_QUESTIONS]) with the full history and returns the next question.
     * The history changes only after a successful reply, so a failed request can simply be retried.
     */
    suspend operator fun invoke(number: Int, answer: String): InterviewReply {
        require(number in 1 until TOTAL_QUESTIONS) { "Use FinishInterviewUseCase for the last answer" }
        val message = answerMessage(number, answer)
        val reply = repository.ask(message, Memory.FULL)
        repository.remember(message, reply)
        return reply
    }
}

/** The app labels every answer, so the model never has to count. */
internal fun answerMessage(number: Int, answer: String) = "Answer $number of $TOTAL_QUESTIONS: ${answer.trim()}"

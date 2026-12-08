package com.task.a31daysandroidai.data.repository.interview

import com.task.a31daysandroidai.data.interview.Memory
import com.task.a31daysandroidai.data.interview.Usage

/** Records what was asked and remembered; [failNext] makes the next request throw. */
class FakeInterviewRepository : InterviewRepository {
    val asked = mutableListOf<Pair<String, Memory>>()
    val remembered = mutableListOf<String>()
    var failNext = false

    override val historySize get() = remembered.size * 2
    override fun start(topic: String, level: String) = Unit

    override suspend fun ask(message: String, memory: Memory): InterviewReply {
        asked += message to memory
        if (failNext) {
            failNext = false
            error("offline")
        }
        val text = if (message.startsWith("Answer 5")) {
            "Score: 7/10\nStrongest: Answer 1\nWeakest: Answer 4\nStudy next: Side effects"
        } else {
            "Next question?"
        }
        return InterviewReply(text, Usage(input = 100, output = 10))
    }

    override fun remember(message: String, reply: InterviewReply) {
        remembered += message
    }
}

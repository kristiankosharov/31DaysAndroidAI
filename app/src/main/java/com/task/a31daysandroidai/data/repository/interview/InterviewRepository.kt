package com.task.a31daysandroidai.data.repository.interview

import com.task.a31daysandroidai.data.interview.Memory
import com.task.a31daysandroidai.data.interview.Usage

/** A model reply with what it cost. */
data class InterviewReply(val text: String, val usage: Usage)

/** One interview at a time: its model and the history the model is shown. */
interface InterviewRepository {
    /** Messages and replies remembered so far. */
    val historySize: Int

    /** Starts a new interview for [topic] and [level], forgetting any previous history. */
    fun start(topic: String, level: String)

    /** Sends [message] with the history that [memory] allows. Does not change the history. */
    suspend fun ask(message: String, memory: Memory): InterviewReply

    /** Adds [message] and its [reply] to the history. Call only after a successful reply. */
    fun remember(message: String, reply: InterviewReply)
}

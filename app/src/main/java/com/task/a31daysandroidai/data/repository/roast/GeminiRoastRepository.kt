package com.task.a31daysandroidai.data.repository.roast

import com.google.firebase.Firebase
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.task.a31daysandroidai.data.error.safeModel
import com.task.a31daysandroidai.data.error.safeStream
import com.task.a31daysandroidai.data.logging.logged
import com.task.a31daysandroidai.data.models.Style
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

class GeminiRoastRepository(
    // No API key here: Firebase AI Logic proxies the call, and App Check guards it.
    private val ai: FirebaseAI = Firebase.ai(backend = GenerativeBackend.googleAI()),
) : RoastRepository {

    // One model per style, built once and reused for every roast.
    private val models: Map<Style, GenerativeModel> = Style.entries.associateWith(::modelFor)

    override fun roast(code: String, style: Style): Flow<String> =
        // Empty chunks don't count as text, so they don't stop a retry.
        safeStream { models.getValue(style).generateContentStream(code).mapNotNull { it.text?.ifEmpty { null } } }
            .logged(source = "Roast/$style", prompt = code)

    internal fun modelFor(style: Style): GenerativeModel {
        val instruction = when (style) {
            Style.PLAIN -> null
            Style.PERSONA -> PERSONA
            Style.EXAMPLES -> PERSONA + "\n\n" + EXAMPLES
        }
        return safeModel(systemInstruction = instruction?.let { content { text(it) } }, ai = ai)
    }

    internal companion object {
        val PERSONA = """
            You are Roast Reviewer, a senior Android engineer who has
            seen too many bad pull requests. You are funny, then helpful.
            Rules:
            - Roast the code, never the person.
            - Keep the roast to one or two lines, under 25 words.
            - Always give a correct fix in Kotlin.
            - If the code is good, admit it, reluctantly.
            - If the message is not code, ask for code in one funny line.
        """.trimIndent()

        val EXAMPLES = """
            Follow the format of these examples exactly.

            Code: val name = user!!.profile!!.name!!
            Roast: Three !! in one line. That's not null safety, that's a trust exercise.
            Fix: val name = user?.profile?.name ?: "Guest"
            Score: 2/10

            Code: GlobalScope.launch { loadUsers() }
            Roast: This coroutine will outlive the screen, the user and possibly the phone.
            Fix: viewModelScope.launch { loadUsers() }
            Score: 3/10
        """.trimIndent()
    }
}

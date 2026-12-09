package com.task.a31daysandroidai.data.repository.summary

import com.google.firebase.ai.GenerativeModel
import com.task.a31daysandroidai.data.error.safeModel
import com.task.a31daysandroidai.data.error.safeStream
import com.task.a31daysandroidai.data.logging.logged
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

class GeminiSummaryRepository(
    private val model: GenerativeModel = safeModel(),
) : CloudSummaryRepository {

    override fun summarize(text: String): Flow<String> {
        val prompt = "Summarise this in up to three short bullets. Start each bullet with \"* \". " +
            "Use only facts from the text.\n\n" + text
        return safeStream {
            model.generateContentStream(prompt)
                .mapNotNull { chunk -> chunk.text?.takeIf { it.isNotEmpty() } }
        }
            .logged(source = "Summary", prompt = prompt)
    }
}

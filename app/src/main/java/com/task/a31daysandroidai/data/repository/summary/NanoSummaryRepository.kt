package com.task.a31daysandroidai.data.repository.summary

import android.content.Context
import com.google.mlkit.genai.common.DownloadCallback
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.summarization.Summarization
import com.google.mlkit.genai.summarization.SummarizationRequest
import com.google.mlkit.genai.summarization.Summarizer
import com.google.mlkit.genai.summarization.SummarizerOptions
import com.google.mlkit.genai.summarization.SummarizerOptions.InputType
import com.google.mlkit.genai.summarization.SummarizerOptions.Language
import com.google.mlkit.genai.summarization.SummarizerOptions.OutputType
import com.task.a31daysandroidai.data.logging.logged
import com.task.a31daysandroidai.data.models.NanoException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.withContext

/**
 * Gemini Nano through ML Kit GenAI Summarization (AICore). Nothing leaves the phone.
 * The engine is created on first use and again after [close], so one instance can serve the whole app.
 */
class NanoSummaryRepository(context: Context) : OnDeviceSummaryRepository {

    private val options = SummarizerOptions.builder(context)
        .setInputType(InputType.ARTICLE)
        .setOutputType(OutputType.THREE_BULLETS)
        .setLanguage(Language.ENGLISH)
        .build()

    private var summarizer: Summarizer? = null

    private val client: Summarizer
        get() = synchronized(this) {
            summarizer ?: Summarization.getClient(options).also { summarizer = it }
        }

    // Check → download with progress if needed → warm the engine, so the first summary starts fast.
    override suspend fun ensureReady(onProgress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        when (client.checkFeatureStatus().await()) {
            FeatureStatus.AVAILABLE -> Unit
            FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> download(onProgress)
            else -> return@withContext false
        }
        client.prepareInferenceEngine().await()
        true
    }

    private suspend fun download(onProgress: (Float) -> Unit) {
        var total = 0L
        client.downloadFeature(object : DownloadCallback {
            override fun onDownloadStarted(bytesToDownload: Long) { total = bytesToDownload }
            override fun onDownloadProgress(totalBytesDownloaded: Long) {
                if (total > 0) onProgress(totalBytesDownloaded.toFloat() / total)
            }
            override fun onDownloadCompleted() = onProgress(1f)
            override fun onDownloadFailed(e: GenAiException) = Unit // the await below throws
        }).await()
    }

    // The streaming callback becomes a Flow; if the screen stops listening, the request is cancelled.
    override fun summarize(text: String): Flow<String> = callbackFlow {
        val request = SummarizationRequest.builder(text).build()
        val future = client.runInference(request) { piece -> trySend(piece) }
        future.addListener({
            try { future.get(); close() } catch (e: Exception) { close(e.cause ?: e) }
        }, Runnable::run)
        awaitClose { future.cancel(true) }
    }
        .catch { e -> throw if (e is GenAiException) NanoException(fallbackReason(e), e) else e }
        .logged(source = "Nano", prompt = text)

    override fun close() = synchronized(this) {
        summarizer?.close()
        summarizer = null
    }

    /** Why the cloud may take over, or null when the text must stay on the phone. */
    private fun fallbackReason(e: GenAiException): String? = when (e.errorCode) {
        // Beta1 has no BACKGROUND_USE_BLOCKED code; a cancelled request is the nearest case.
        GenAiException.ErrorCode.CANCELLED -> null
        GenAiException.ErrorCode.BUSY -> "Gemini Nano was busy"
        GenAiException.ErrorCode.REQUEST_TOO_LARGE -> "Too long for on-device"
        else -> "On-device error ${e.errorCode}"
    }
}

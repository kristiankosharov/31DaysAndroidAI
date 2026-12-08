package com.task.a31daysandroidai.data.repository.device

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.summarization.Summarization
import com.google.mlkit.genai.summarization.SummarizerOptions
import com.google.mlkit.genai.summarization.SummarizerOptions.InputType
import com.google.mlkit.genai.summarization.SummarizerOptions.Language
import com.google.mlkit.genai.summarization.SummarizerOptions.OutputType
import com.task.a31daysandroidai.data.models.DeviceFacts
import com.task.a31daysandroidai.data.models.LocalModel
import com.task.a31daysandroidai.data.models.NanoStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.withContext

/** Reads ActivityManager, StatFs and Build, and asks AICore (via ML Kit GenAI) about Gemini Nano. */
class AndroidDeviceRepository(
    private val context: Context,
) : DeviceRepository {

    // Real .litertlm files from Google's LiteRT-LM model list.
    override val catalogue = listOf(
        LocalModel("FunctionGemma 270M", 0.29, "not published"),
        LocalModel("Gemma 3 1B", 1.0, "33 tokens/s, Galaxy S24 Ultra CPU"),
        LocalModel("Gemma 4 E2B", 2.58, "47 tokens/s, Galaxy S26 Ultra CPU"),
        LocalModel("Gemma 4 E4B", 3.65, "18 tokens/s, Galaxy S26 Ultra CPU"),
    )

    override suspend fun readFacts(): DeviceFacts = withContext(Dispatchers.IO) {
        val am = context.getSystemService(ActivityManager::class.java)
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val gb = 1_000_000_000.0
        DeviceFacts(
            name = "${Build.MANUFACTURER} ${Build.MODEL}",
            chip = if (Build.VERSION.SDK_INT >= 31) "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}" else "Unknown",
            android = Build.VERSION.SDK_INT,
            totalRamGb = mem.totalMem / gb,
            freeRamGb = mem.availMem / gb,
            freeStorageGb = StatFs(context.filesDir.path).availableBytes / gb,
            lowRam = am.isLowRamDevice,
        )
    }

    override suspend fun checkNano(): NanoStatus = withContext(Dispatchers.IO) {
        val summarizer = Summarization.getClient(
            SummarizerOptions.builder(context)
                .setInputType(InputType.ARTICLE)
                .setOutputType(OutputType.ONE_BULLET)
                .setLanguage(Language.ENGLISH)
                .build()
        )
        try {
            when (summarizer.checkFeatureStatus().await()) {
                FeatureStatus.AVAILABLE -> NanoStatus.AVAILABLE
                FeatureStatus.DOWNLOADABLE -> NanoStatus.DOWNLOADABLE
                FeatureStatus.DOWNLOADING -> NanoStatus.DOWNLOADING
                else -> NanoStatus.UNAVAILABLE
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            NanoStatus.UNAVAILABLE
        } finally {
            summarizer.close()
        }
    }
}

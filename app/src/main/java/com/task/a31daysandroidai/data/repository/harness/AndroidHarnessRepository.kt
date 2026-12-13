package com.task.a31daysandroidai.data.repository.harness

import android.content.Context
import android.os.PowerManager
import com.task.a31daysandroidai.data.error.MODEL_NAME
import com.task.a31daysandroidai.data.models.EngineChoice
import com.task.a31daysandroidai.data.models.Where
import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Device engines for Day 12's downloads in noBackupFilesDir (a .part file isn't finished, so it's skipped). */
class AndroidHarnessRepository(
    private val context: Context,
    private val llm: LocalLlmRepository,
) : HarnessRepository {

    override suspend fun choices(): List<EngineChoice> = withContext(Dispatchers.IO) {
        val device = context.noBackupFilesDir.listFiles { f -> f.extension == "litertlm" }.orEmpty()
            .sortedBy { it.length() }
            .map { EngineChoice(id = it.name, label = "Device · ${it.nameWithoutExtension}", where = Where.DEVICE) }
        device + EngineChoice(id = CLOUD_ID, label = "Cloud · $MODEL_NAME", where = Where.CLOUD)
    }

    override fun engine(choice: EngineChoice): InferenceEngine = when (choice.where) {
        Where.DEVICE -> DeviceEngine(llm, File(context.noBackupFilesDir, choice.id))
        Where.CLOUD -> CloudEngine()
    }

    override fun thermalStatus(): Int = context.getSystemService(PowerManager::class.java).currentThermalStatus

    private companion object {
        const val CLOUD_ID = "cloud"
    }
}

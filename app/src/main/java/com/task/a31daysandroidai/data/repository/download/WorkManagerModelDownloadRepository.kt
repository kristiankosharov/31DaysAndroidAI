package com.task.a31daysandroidai.data.repository.download

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.models.ModelState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.concurrent.TimeUnit

/** Runs [ModelDownloadWorker] as unique work per model, so a model never downloads twice at once. */
class WorkManagerModelDownloadRepository(private val context: Context) : ModelDownloadRepository {

    private val workManager get() = WorkManager.getInstance(context)

    override fun state(model: ModelSpec): Flow<ModelState> =
        workManager.getWorkInfosForUniqueWorkFlow(model.workName).map { infos ->
            toModelState(model, fileExists = file(model).exists(), info = infos.firstOrNull())
        }

    override fun start(model: ModelSpec, wifiOnly: Boolean, replace: Boolean) {
        val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setInputData(workDataOf(ModelDownloadWorker.KEY_FILE to model.fileName))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .setRequiresStorageNotLow(true)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        // KEEP ignores a second tap while a download exists; a finished (failed) one is replaced anyway.
        workManager.enqueueUniqueWork(
            model.workName,
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request,
        )
    }

    override fun cancel(model: ModelSpec) {
        workManager.cancelUniqueWork(model.workName)
    }

    override fun file(model: ModelSpec): File = modelFile(context, model)
}

/** Maps WorkManager's state onto the screen's. The checked file wins: once it exists the model is Ready. */
internal fun toModelState(model: ModelSpec, fileExists: Boolean, info: WorkInfo?): ModelState = when {
    fileExists -> ModelState.Ready
    info == null -> ModelState.NotDownloaded
    info.state == WorkInfo.State.ENQUEUED || info.state == WorkInfo.State.BLOCKED -> ModelState.Waiting
    info.state == WorkInfo.State.RUNNING ->
        if (info.progress.getString(ModelDownloadWorker.KEY_STAGE) == ModelDownloadWorker.STAGE_CHECKING) {
            ModelState.Checking
        } else {
            ModelState.Downloading(
                doneMb = info.progress.getLong(ModelDownloadWorker.KEY_DONE, 0) / 1_000_000,
                totalMb = model.sizeMb,
            )
        }
    info.state == WorkInfo.State.FAILED ->
        ModelState.Failed(info.outputData.getString(ModelDownloadWorker.KEY_ERROR) ?: "Unknown error")
    else -> ModelState.NotDownloaded // cancelled, or succeeded but the file was deleted since
}

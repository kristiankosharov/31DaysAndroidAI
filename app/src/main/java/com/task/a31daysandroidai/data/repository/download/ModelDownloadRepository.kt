package com.task.a31daysandroidai.data.repository.download

import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.models.ModelState
import kotlinx.coroutines.flow.Flow
import java.io.File

/** Downloads models in the background, each on its own; it survives the app closing and resumes after a lost connection. */
interface ModelDownloadRepository {
    /** [model]'s download state, updated as it changes. Ready as soon as the checked file exists. */
    fun state(model: ModelSpec): Flow<ModelState>

    /**
     * Starts [model]'s download. A second call while one exists does nothing, unless [replace]:
     * then it restarts with the new network rule and resumes from the bytes already downloaded.
     */
    fun start(model: ModelSpec, wifiOnly: Boolean, replace: Boolean = false)

    /** Stops [model]'s download; the bytes so far stay, so the next start resumes. */
    fun cancel(model: ModelSpec)

    /** Where [model] is once downloaded. */
    fun file(model: ModelSpec): File
}

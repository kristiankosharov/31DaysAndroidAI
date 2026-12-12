package com.task.a31daysandroidai.data.repository.download

import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.models.ModelState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/** Emits whatever the test puts in [states] (NotDownloaded by default); records every start and cancel. */
class FakeModelDownloadRepository : ModelDownloadRepository {
    private val flows = mutableMapOf<String, MutableStateFlow<ModelState>>()
    data class Start(val model: ModelSpec, val wifiOnly: Boolean, val replace: Boolean)
    val starts = mutableListOf<Start>()
    val cancels = mutableListOf<ModelSpec>()

    fun states(model: ModelSpec) = flows.getOrPut(model.fileName) { MutableStateFlow(ModelState.NotDownloaded) }

    override fun state(model: ModelSpec): Flow<ModelState> = states(model)

    override fun start(model: ModelSpec, wifiOnly: Boolean, replace: Boolean) {
        starts += Start(model, wifiOnly, replace)
    }

    override fun cancel(model: ModelSpec) { cancels += model }

    override fun file(model: ModelSpec) = File("/data/no_backup/${model.fileName}")
}

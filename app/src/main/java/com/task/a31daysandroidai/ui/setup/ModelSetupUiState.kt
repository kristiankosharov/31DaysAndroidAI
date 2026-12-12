package com.task.a31daysandroidai.ui.setup

import com.task.a31daysandroidai.data.models.MODELS
import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.models.ModelState

data class ModelSetupUiState(
    val models: List<ModelSpec> = MODELS,
    /** By [ModelSpec.fileName]; a model is missing until WorkManager first answers for it. */
    val states: Map<String, ModelState> = emptyMap(),
    val wifiOnly: Boolean = true,
    /** The model "Start chatting" is loading into memory, if any. */
    val loading: ModelSpec? = null,
    /** The last load failure, and for which model. */
    val loadError: LoadError? = null,
    /** A model is loaded: the screen should open the chat, then send ChatOpened. */
    val openChat: Boolean = false,
) {
    fun stateOf(model: ModelSpec): ModelState? = states[model.fileName]
}

data class LoadError(val model: ModelSpec, val message: String)

/** A download that exists and hasn't finished: changing Wi-Fi only restarts it under the new rule. */
internal val ModelState?.isActive: Boolean
    get() = this is ModelState.Waiting || this is ModelState.Downloading

package com.task.a31daysandroidai.ui.localchat

import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.ReplyStats
import kotlin.math.roundToInt

internal fun loadedLabel(model: LoadedModel): String =
    "${model.name} · ${model.backend} · loaded in ${"%,d".format(model.loadMs)} ms"

internal fun statsLabel(stats: ReplyStats): String =
    "First token ${"%,d".format(stats.firstTokenMs)} ms · ≈ ${stats.tokensPerSecond.roundToInt()} tokens/s"

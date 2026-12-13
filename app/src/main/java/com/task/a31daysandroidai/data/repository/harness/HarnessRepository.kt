package com.task.a31daysandroidai.data.repository.harness

import com.task.a31daysandroidai.data.models.EngineChoice

/** The engines the harness can time, and the phone's temperature. */
interface HarnessRepository {
    /** One device engine per downloaded .litertlm file (smallest first), then the cloud engine. Main-safe. */
    suspend fun choices(): List<EngineChoice>

    /** A new, unprepared engine for [choice]. */
    fun engine(choice: EngineChoice): InferenceEngine

    /** PowerManager.currentThermalStatus: 0 = none … 6 = shutdown. */
    fun thermalStatus(): Int
}

package com.task.a31daysandroidai.data.repository.roast

import com.task.a31daysandroidai.data.models.Style
import kotlinx.coroutines.flow.Flow

interface RoastRepository {
    /** Streams the roast of [code] in the given prompt [style], one text chunk at a time. */
    fun roast(code: String, style: Style): Flow<String>
}

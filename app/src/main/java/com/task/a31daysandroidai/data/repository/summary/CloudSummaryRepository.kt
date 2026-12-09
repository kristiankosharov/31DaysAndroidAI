package com.task.a31daysandroidai.data.repository.summary

import kotlinx.coroutines.flow.Flow

/** Summarises text in the cloud, in the same shape as on-device: up to three "* " bullets. */
interface CloudSummaryRepository {
    fun summarize(text: String): Flow<String>
}

package com.task.a31daysandroidai.data.repository.quiz

import com.task.a31daysandroidai.data.quiz.Report

/** Questions players flagged as wrong. */
interface ReportRepository {
    val reports: List<Report>
    fun add(report: Report)
}

/** Keeps reports in memory for as long as the app process lives. */
class InMemoryReportRepository : ReportRepository {
    private val saved = mutableListOf<Report>()

    override val reports: List<Report> get() = synchronized(saved) { saved.toList() }

    override fun add(report: Report) {
        synchronized(saved) { saved += report }
    }
}

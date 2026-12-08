package com.task.a31daysandroidai.domain.usecase.quiz

import com.task.a31daysandroidai.data.logging.AiLog
import com.task.a31daysandroidai.data.quiz.Question
import com.task.a31daysandroidai.data.quiz.Report
import com.task.a31daysandroidai.data.repository.quiz.ReportRepository

class ReportQuestionUseCase(
    private val repository: ReportRepository,
) {
    operator fun invoke(topic: String, question: Question) {
        repository.add(Report(topic, question))
        AiLog.step("Quiz", "Reported (${repository.reports.size} so far): ${question.question}")
    }
}

package com.task.a31daysandroidai.di

import com.task.a31daysandroidai.data.repository.GeminiChatRepository
import com.task.a31daysandroidai.data.repository.GeminiInterviewRepository
import com.task.a31daysandroidai.data.repository.GeminiQuizRepository
import com.task.a31daysandroidai.data.repository.InMemoryReportRepository
import com.task.a31daysandroidai.data.repository.GeminiRoastRepository
import com.task.a31daysandroidai.data.repository.LocalSamplerRepository
import com.task.a31daysandroidai.domain.usecase.AnswerQuestionUseCase
import com.task.a31daysandroidai.domain.usecase.AskAiUseCase
import com.task.a31daysandroidai.domain.usecase.FinishInterviewUseCase
import com.task.a31daysandroidai.domain.usecase.InterviewUseCases
import com.task.a31daysandroidai.domain.usecase.NewGameUseCase
import com.task.a31daysandroidai.domain.usecase.ReportQuestionUseCase
import com.task.a31daysandroidai.domain.usecase.RoastCodeUseCase
import com.task.a31daysandroidai.domain.usecase.SampleWordsUseCase
import com.task.a31daysandroidai.domain.usecase.SendPromptUseCase
import com.task.a31daysandroidai.domain.usecase.StartInterviewUseCase

/**
 * Builds the use cases each screen needs, so ViewModels only ever see use cases, never repositories.
 * Every call returns new instances: each ViewModel gets its own.
 */
object AppModule {

    // App-wide, so reports outlive any one game or screen.
    private val reportRepository by lazy { InMemoryReportRepository() }

    // Holds no game state, so one instance (and its two models) serves every quiz.
    private val quizRepository by lazy { GeminiQuizRepository() }

    fun sendPromptUseCase() = SendPromptUseCase(GeminiChatRepository())

    fun sampleWordsUseCase() = SampleWordsUseCase(LocalSamplerRepository())

    fun roastCodeUseCase() = RoastCodeUseCase(GeminiRoastRepository())

    fun interviewUseCases(): InterviewUseCases {
        // One repository per interview, shared by its three steps.
        val repository = GeminiInterviewRepository()
        return InterviewUseCases(
            start = StartInterviewUseCase(repository),
            answer = AnswerQuestionUseCase(repository),
            finish = FinishInterviewUseCase(repository),
        )
    }

    fun newGameUseCase() = NewGameUseCase(quizRepository)

    fun askAiUseCase() = AskAiUseCase(quizRepository)

    fun reportQuestionUseCase() = ReportQuestionUseCase(reportRepository)
}

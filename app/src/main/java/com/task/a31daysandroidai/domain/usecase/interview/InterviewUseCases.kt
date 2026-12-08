package com.task.a31daysandroidai.domain.usecase.interview

/** The three steps of one interview. They must share one repository, which holds the history. */
class InterviewUseCases(
    val start: StartInterviewUseCase,
    val answer: AnswerQuestionUseCase,
    val finish: FinishInterviewUseCase,
)

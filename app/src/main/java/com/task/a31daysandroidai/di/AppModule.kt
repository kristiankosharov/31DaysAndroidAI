package com.task.a31daysandroidai.di

import com.task.a31daysandroidai.data.models.CloudPolicy
import android.content.Context
import com.task.a31daysandroidai.data.repository.device.AndroidDeviceRepository
import com.task.a31daysandroidai.data.repository.harness.AndroidHarnessRepository
import com.task.a31daysandroidai.data.repository.harness.CloudEngine
import com.task.a31daysandroidai.data.repository.harness.DeviceEngine
import com.task.a31daysandroidai.data.repository.router.AndroidConditionsRepository
import com.task.a31daysandroidai.data.repository.router.DefaultRouterEngineRepository
import com.task.a31daysandroidai.data.repository.router.InMemoryRouteLogRepository
import com.task.a31daysandroidai.data.repository.settings.DataStoreSettingsRepository
import com.task.a31daysandroidai.data.router.ROUTER_MODEL
import com.task.a31daysandroidai.domain.usecase.router.AskRouterUseCase
import com.task.a31daysandroidai.domain.usecase.router.CloseRouterDeviceUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveCloudPolicyUseCase
import com.task.a31daysandroidai.domain.usecase.router.ObserveNetworkUseCase
import com.task.a31daysandroidai.domain.usecase.router.ObserveRouteLogUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveDownloadWifiOnlyUseCase
import com.task.a31daysandroidai.domain.usecase.settings.SetDownloadWifiOnlyUseCase
import com.task.a31daysandroidai.domain.usecase.router.PrepareRouterDeviceUseCase
import com.task.a31daysandroidai.domain.usecase.settings.SetCloudPolicyUseCase
import com.task.a31daysandroidai.data.repository.download.WorkManagerModelDownloadRepository
import com.task.a31daysandroidai.data.repository.chat.GeminiChatRepository
import com.task.a31daysandroidai.data.repository.interview.GeminiInterviewRepository
import com.task.a31daysandroidai.data.repository.localchat.LiteRtLlmRepository
import com.task.a31daysandroidai.data.repository.quiz.GeminiQuizRepository
import com.task.a31daysandroidai.data.repository.quiz.InMemoryReportRepository
import com.task.a31daysandroidai.data.repository.roast.GeminiRoastRepository
import com.task.a31daysandroidai.data.repository.sampling.LocalSamplerRepository
import com.task.a31daysandroidai.data.repository.summary.GeminiSummaryRepository
import com.task.a31daysandroidai.data.repository.summary.NanoSummaryRepository
import com.task.a31daysandroidai.domain.usecase.bench.BenchModelUseCase
import com.task.a31daysandroidai.domain.usecase.bench.ListModelFilesUseCase
import com.task.a31daysandroidai.domain.usecase.download.CancelModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.harness.ListEnginesUseCase
import com.task.a31daysandroidai.domain.usecase.harness.RunHarnessUseCase
import com.task.a31daysandroidai.domain.usecase.download.LoadDownloadedModelUseCase
import com.task.a31daysandroidai.domain.usecase.download.ObserveModelStateUseCase
import com.task.a31daysandroidai.domain.usecase.download.StartModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.interview.AnswerQuestionUseCase
import com.task.a31daysandroidai.domain.usecase.quiz.AskAiUseCase
import com.task.a31daysandroidai.domain.usecase.device.CheckNanoUseCase
import com.task.a31daysandroidai.domain.usecase.interview.FinishInterviewUseCase
import com.task.a31daysandroidai.domain.usecase.interview.InterviewUseCases
import com.task.a31daysandroidai.domain.usecase.quiz.NewGameUseCase
import com.task.a31daysandroidai.domain.usecase.device.RateModelsUseCase
import com.task.a31daysandroidai.domain.usecase.device.ReadDeviceFactsUseCase
import com.task.a31daysandroidai.domain.usecase.quiz.ReportQuestionUseCase
import com.task.a31daysandroidai.domain.usecase.roast.RoastCodeUseCase
import com.task.a31daysandroidai.domain.usecase.sampling.SampleWordsUseCase
import com.task.a31daysandroidai.domain.usecase.chat.SendPromptUseCase
import com.task.a31daysandroidai.domain.usecase.interview.StartInterviewUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.CompactLocalChatUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.LoadLocalModelUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.NewLocalChatUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.ReleaseLocalModelUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.SendLocalMessageUseCase
import com.task.a31daysandroidai.domain.usecase.summary.ChooseRouteUseCase
import com.task.a31daysandroidai.domain.usecase.summary.PrepareNanoUseCase
import com.task.a31daysandroidai.domain.usecase.summary.ReleaseNanoUseCase
import com.task.a31daysandroidai.domain.usecase.summary.SummarizeInCloudUseCase
import com.task.a31daysandroidai.domain.usecase.summary.SummarizeOnDeviceUseCase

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

    // The device repository is stateless, so each use case can have its own.
    fun readDeviceFactsUseCase(context: Context) = ReadDeviceFactsUseCase(deviceRepository(context))

    fun checkNanoUseCase(context: Context) = CheckNanoUseCase(deviceRepository(context))

    fun rateModelsUseCase(context: Context) = RateModelsUseCase(deviceRepository(context))

    fun prepareNanoUseCase(context: Context) = PrepareNanoUseCase(nanoSummaryRepository(context))

    fun chooseRouteUseCase() = ChooseRouteUseCase()

    fun summarizeOnDeviceUseCase(context: Context) =
        SummarizeOnDeviceUseCase(nanoSummaryRepository(context), summarizeInCloudUseCase())

    fun summarizeInCloudUseCase() = SummarizeInCloudUseCase(GeminiSummaryRepository())

    fun releaseNanoUseCase(context: Context) = ReleaseNanoUseCase(nanoSummaryRepository(context))

    // App-wide, so every summary use case talks to the same Nano engine; it re-opens after a release.
    @Volatile private var nanoSummaryRepository: NanoSummaryRepository? = null

    private fun nanoSummaryRepository(context: Context): NanoSummaryRepository =
        nanoSummaryRepository ?: synchronized(this) {
            nanoSummaryRepository ?: NanoSummaryRepository(context.applicationContext).also { nanoSummaryRepository = it }
        }

    fun loadLocalModelUseCase(context: Context) = LoadLocalModelUseCase(localLlmRepository(context))

    fun newLocalChatUseCase(context: Context) = NewLocalChatUseCase(localLlmRepository(context))

    fun sendLocalMessageUseCase(context: Context) = SendLocalMessageUseCase(localLlmRepository(context))

    fun compactLocalChatUseCase(context: Context) = CompactLocalChatUseCase(localLlmRepository(context))

    fun releaseLocalModelUseCase(context: Context) = ReleaseLocalModelUseCase(localLlmRepository(context))

    fun listModelFilesUseCase(context: Context) = ListModelFilesUseCase(localLlmRepository(context))

    // Shares the chat's repository, so loading a model to bench frees any model the chat left loaded.
    fun benchModelUseCase(context: Context) = BenchModelUseCase(localLlmRepository(context))

    // The download lives in WorkManager, so the repository holds no state and each use case can have its own.
    fun observeModelStateUseCase(context: Context) = ObserveModelStateUseCase(modelDownloadRepository(context))

    fun startModelDownloadUseCase(context: Context) = StartModelDownloadUseCase(modelDownloadRepository(context))

    fun cancelModelDownloadUseCase(context: Context) = CancelModelDownloadUseCase(modelDownloadRepository(context))

    // Shares the chat's repository, so the chat opens on the model loaded here.
    fun loadDownloadedModelUseCase(context: Context) =
        LoadDownloadedModelUseCase(modelDownloadRepository(context), localLlmRepository(context))

    fun listEnginesUseCase(context: Context) = ListEnginesUseCase(harnessRepository(context))

    // Device engines share the chat's repository, so a harness run frees any model the chat left loaded.
    fun runHarnessUseCase(context: Context) = RunHarnessUseCase(harnessRepository(context))

    private fun harnessRepository(context: Context) =
        AndroidHarnessRepository(context.applicationContext, localLlmRepository(context))

    fun observeCloudPolicyUseCase(context: Context) = ObserveCloudPolicyUseCase(settingsRepository(context))

    fun setCloudPolicyUseCase(context: Context) = SetCloudPolicyUseCase(settingsRepository(context))

    // For the app-wide CloudGate, which every Gemini call checks.
    fun cloudPolicies(context: Context) = settingsRepository(context).cloudPolicy

    fun observeRouteLogUseCase() = ObserveRouteLogUseCase(routeLogRepository)

    fun prepareRouterDeviceUseCase(context: Context) = PrepareRouterDeviceUseCase(routerEngineRepository(context))

    fun closeRouterDeviceUseCase(context: Context) = CloseRouterDeviceUseCase(routerEngineRepository(context))

    fun observeDownloadWifiOnlyUseCase(context: Context) = ObserveDownloadWifiOnlyUseCase(settingsRepository(context))

    fun setDownloadWifiOnlyUseCase(context: Context) = SetDownloadWifiOnlyUseCase(settingsRepository(context))

    fun observeNetworkUseCase(context: Context) = ObserveNetworkUseCase(conditionsRepository(context))

    fun askRouterUseCase(context: Context) = AskRouterUseCase(
        engines = routerEngineRepository(context),
        conditions = conditionsRepository(context),
        settings = settingsRepository(context),
        log = routeLogRepository,
    )

    private fun conditionsRepository(context: Context) = AndroidConditionsRepository(context.applicationContext)

    // DataStore keeps one instance per file itself, so the repository can be new each time.
    private fun settingsRepository(context: Context) = DataStoreSettingsRepository(context.applicationContext)

    // App-wide and in memory: the last 50 decisions outlive the screen, not the process.
    private val routeLogRepository by lazy { InMemoryRouteLogRepository() }

    // App-wide, so "prepared" means the same thing to every use case. The device engine shares the chat's
    // repository: never two models in memory.
    @Volatile private var routerEngineRepository: DefaultRouterEngineRepository? = null

    private fun routerEngineRepository(context: Context): DefaultRouterEngineRepository =
        routerEngineRepository ?: synchronized(this) {
            routerEngineRepository ?: run {
                val file = modelDownloadRepository(context).file(ROUTER_MODEL)
                DefaultRouterEngineRepository(
                    device = DeviceEngine(localLlmRepository(context), file),
                    cloud = CloudEngine(),
                    modelFile = file,
                ).also { routerEngineRepository = it }
            }
        }

    private fun modelDownloadRepository(context: Context) = WorkManagerModelDownloadRepository(context.applicationContext)

    // App-wide: one engine holds a gigabyte of weights, so every local chat use case shares it.
    @Volatile private var localLlmRepository: LiteRtLlmRepository? = null

    private fun localLlmRepository(context: Context): LiteRtLlmRepository =
        localLlmRepository ?: synchronized(this) {
            localLlmRepository ?: LiteRtLlmRepository(context.applicationContext).also { localLlmRepository = it }
        }

    // Application context: the repository must not hold on to an Activity.
    private fun deviceRepository(context: Context) = AndroidDeviceRepository(context.applicationContext)
}

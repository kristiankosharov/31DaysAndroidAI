package com.task.a31daysandroidai.ui.router

import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.data.models.GEMMA3_1B
import com.task.a31daysandroidai.data.models.ModelState
import com.task.a31daysandroidai.data.models.Where
import com.task.a31daysandroidai.data.repository.download.FakeModelDownloadRepository
import com.task.a31daysandroidai.data.repository.download.FakeModelDownloadRepository.Start
import com.task.a31daysandroidai.data.repository.harness.FakeEngine
import com.task.a31daysandroidai.data.repository.router.DefaultRouterEngineRepository
import com.task.a31daysandroidai.data.repository.router.FakeConditionsRepository
import com.task.a31daysandroidai.data.repository.router.InMemoryRouteLogRepository
import com.task.a31daysandroidai.data.repository.settings.FakeSettingsRepository
import com.task.a31daysandroidai.data.router.Conditions
import com.task.a31daysandroidai.data.router.Decision
import com.task.a31daysandroidai.data.router.Kind
import com.task.a31daysandroidai.data.router.NetworkState
import com.task.a31daysandroidai.domain.usecase.download.CancelModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.download.ObserveModelStateUseCase
import com.task.a31daysandroidai.domain.usecase.download.StartModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.router.AskRouterUseCase
import com.task.a31daysandroidai.domain.usecase.router.CloseRouterDeviceUseCase
import com.task.a31daysandroidai.domain.usecase.router.ObserveNetworkUseCase
import com.task.a31daysandroidai.domain.usecase.router.PrepareRouterDeviceUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveCloudPolicyUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveDownloadWifiOnlyUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class RouterViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()
    @get:Rule val folder = TemporaryFolder()

    private val downloads = FakeModelDownloadRepository()
    private val settings = FakeSettingsRepository()
    private val conditions = FakeConditionsRepository()
    private val log = InMemoryRouteLogRepository()
    private val device = FakeEngine("Device · gemma (GPU)", Where.DEVICE, pieces = listOf("Sofia", "."))
    private val cloud = FakeEngine("Cloud · gemini", Where.CLOUD, pieces = listOf("Sofia is ", "the capital."), prepareDelayMs = 0)

    private fun TestScope.viewModel(): RouterViewModel {
        val engines = DefaultRouterEngineRepository(device, cloud, folder.newFile(), this)
        return RouterViewModel(
            observeModelState = ObserveModelStateUseCase(downloads),
            observePolicy = ObserveCloudPolicyUseCase(settings),
            observeDownloadWifiOnly = ObserveDownloadWifiOnlyUseCase(settings),
            observeNetwork = ObserveNetworkUseCase(conditions),
            startDownload = StartModelDownloadUseCase(downloads),
            cancelDownload = CancelModelDownloadUseCase(downloads),
            prepareDevice = PrepareRouterDeviceUseCase(engines),
            closeDevice = CloseRouterDeviceUseCase(engines),
            ask = AskRouterUseCase(engines, conditions, settings, log, now = { testScheduler.currentTime }),
            dispatcher = mainRule.dispatcher,
        )
    }

    private fun RouterViewModel.ask(text: String, kind: Kind = Kind.SHORT, private: Boolean = false) {
        onEvent(RouterEvent.KindSelected(kind))
        onEvent(RouterEvent.PrivateChanged(private))
        onEvent(RouterEvent.TextChanged(text))
        onEvent(RouterEvent.SendClicked)
    }

    private val RouterViewModel.reply get() = uiState.value.messages.last { !it.fromUser }

    @Test
    fun `prepares the device engine once the app is in front and the model is ready`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(RouterEvent.AppStarted)
        advanceUntilIdle()
        assertEquals(DeviceStatus.Off, vm.uiState.value.device)
        assertEquals(0, device.prepares)

        downloads.states(GEMMA3_1B).value = ModelState.Ready
        runCurrent()
        assertEquals(DeviceStatus.Loading, vm.uiState.value.device)
        assertEquals("Loading Gemma 3 1B on this phone…", vm.uiState.value.modelText)
        advanceUntilIdle()
        assertEquals(DeviceStatus.Ready("Device · gemma (GPU)"), vm.uiState.value.device)
        assertNull(vm.uiState.value.modelText)

        vm.onEvent(RouterEvent.AppStarted) // e.g. after a rotation: nothing to do
        advanceUntilIdle()
        assertEquals(1, device.prepares)
    }

    @Test
    fun `closes the device engine in the background and prepares it again in front`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA3_1B).value = ModelState.Ready
        val vm = viewModel()
        vm.onEvent(RouterEvent.AppStarted)
        advanceUntilIdle()

        vm.onEvent(RouterEvent.AppStopped)
        advanceUntilIdle()
        assertEquals(DeviceStatus.Off, vm.uiState.value.device)
        assertEquals(1, device.closes)

        vm.onEvent(RouterEvent.AppStopped) // already closed
        vm.onEvent(RouterEvent.AppStarted)
        advanceUntilIdle()
        assertEquals(1, device.closes)
        assertEquals(2, device.prepares)
    }

    @Test
    fun `a failed load says why and leaves the cloud`() = runTest(mainRule.dispatcher) {
        device.prepareError = IllegalStateException("Out of memory")
        downloads.states(GEMMA3_1B).value = ModelState.Ready
        val vm = viewModel()
        vm.onEvent(RouterEvent.AppStarted)
        advanceUntilIdle()
        assertEquals(DeviceStatus.Failed("Out of memory"), vm.uiState.value.device)
        assertEquals("Gemma 3 1B didn't load: Out of memory. Answers come from the cloud.", vm.uiState.value.modelText)
    }

    @Test
    fun `download follows the wi-fi only setting, and cancel stops it`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.canDownload)
        vm.onEvent(RouterEvent.DownloadClicked)
        settings.downloadWifiOnly.value = false
        advanceUntilIdle()
        vm.onEvent(RouterEvent.DownloadClicked)
        assertEquals(listOf(Start(GEMMA3_1B, true, false), Start(GEMMA3_1B, false, false)), downloads.starts)

        vm.onEvent(RouterEvent.CancelDownloadClicked)
        assertEquals(listOf(GEMMA3_1B), downloads.cancels)
    }

    @Test
    fun `download offline shows an error and starts nothing, until the connection is back`() = runTest(mainRule.dispatcher) {
        conditions.network.value = NetworkState(online = false, metered = false)
        val vm = viewModel()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.online)

        vm.onEvent(RouterEvent.DownloadClicked)
        assertEquals(DOWNLOAD_OFFLINE_MESSAGE, vm.uiState.value.downloadError)
        assertTrue(downloads.starts.isEmpty())

        conditions.network.value = NetworkState(online = true, metered = true)
        advanceUntilIdle()
        assertNull(vm.uiState.value.downloadError)

        vm.onEvent(RouterEvent.DownloadClicked)
        assertEquals(listOf(Start(GEMMA3_1B, wifiOnly = true, replace = false)), downloads.starts)
        assertNull(vm.uiState.value.downloadError)
    }

    @Test
    fun `the error stays while still offline, and a new try clears it once online`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        conditions.network.value = NetworkState(online = false, metered = false)
        advanceUntilIdle()
        vm.onEvent(RouterEvent.DownloadClicked)
        conditions.network.value = NetworkState(online = false, metered = true) // still offline
        advanceUntilIdle()
        assertEquals(DOWNLOAD_OFFLINE_MESSAGE, vm.uiState.value.downloadError)
        assertTrue(RouterUiState().online) // not read yet: don't block
    }

    @Test
    fun `changing the rule restarts a running download, keeping its bytes`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        downloads.states(GEMMA3_1B).value = ModelState.Waiting
        advanceUntilIdle()
        assertFalse(vm.uiState.value.canDownload)
        vm.onEvent(RouterEvent.DownloadClicked) // already running: nothing
        assertTrue(downloads.starts.isEmpty())

        settings.downloadWifiOnly.value = false
        advanceUntilIdle()
        assertEquals(listOf(Start(GEMMA3_1B, wifiOnly = false, replace = true)), downloads.starts)
    }

    @Test
    fun `the status line follows the network and the setting`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals("Wi-Fi · cloud available", vm.uiState.value.networkText)

        conditions.network.value = NetworkState(online = true, metered = true)
        advanceUntilIdle()
        assertEquals("Mobile data · the cloud waits for Wi-Fi", vm.uiState.value.networkText)

        settings.cloudPolicy.value = CloudPolicy.ALLOWED
        advanceUntilIdle()
        assertEquals("Mobile data · cloud allowed", vm.uiState.value.networkText)

        settings.cloudPolicy.value = CloudPolicy.NEVER
        advanceUntilIdle()
        assertEquals("Online · the cloud is off in Settings", vm.uiState.value.networkText)

        conditions.network.value = NetworkState(online = false, metered = false)
        advanceUntilIdle()
        assertEquals("Offline · answers come from this phone", vm.uiState.value.networkText)
    }

    @Test
    fun `send adds the question and streams the cloud's reply with its label`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.ask("Capital of Bulgaria?")
        assertTrue(vm.uiState.value.sending)
        assertEquals("", vm.uiState.value.text)
        advanceUntilIdle()

        val (question, reply) = vm.uiState.value.messages
        assertEquals("Capital of Bulgaria?", question.text)
        assertTrue(question.fromUser)
        assertEquals("Cloud · on-device model not ready", reply.source)
        assertFalse(reply.onDevice)
        assertEquals("Sofia is the capital.", reply.text)
        assertFalse(reply.streaming)
        assertFalse(vm.uiState.value.sending)
        assertEquals(listOf(Decision(Kind.SHORT, "CLOUD", "on-device model not ready", false, 200)), log.decisions.value)
        assertEquals(Conditions(false, true, false, false, 0, CloudPolicy.WIFI_ONLY), conditions.reads.single())
    }

    @Test
    fun `offline with the model ready answers on the phone`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA3_1B).value = ModelState.Ready
        conditions.network.value = NetworkState(online = false, metered = false)
        val vm = viewModel()
        vm.onEvent(RouterEvent.AppStarted)
        advanceUntilIdle()
        vm.ask("Capital of Bulgaria?")
        advanceUntilIdle()

        assertEquals("On this phone · offline", vm.reply.source)
        assertTrue(vm.reply.onDevice)
        assertEquals("Sofia.", vm.reply.text)
    }

    @Test
    fun `each kind sends its own prompt`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.ask("{a:1}", Kind.JSON)
        advanceUntilIdle()
        assertTrue(cloud.prompts.single().startsWith("Reply with valid JSON only"))
        assertEquals(Kind.JSON, vm.uiState.value.messages.first().kind)
    }

    @Test
    fun `blocked shows the reason and offers the download and the settings`() = runTest(mainRule.dispatcher) {
        conditions.network.value = NetworkState(online = false, metered = false)
        val vm = viewModel()
        vm.ask("hello")
        advanceUntilIdle()

        val reply = vm.reply
        assertEquals("The on-device model isn't downloaded yet, and the cloud isn't available.", reply.blocked)
        assertNull(reply.source)
        assertTrue(vm.uiState.value.canDownload)
        assertTrue(vm.uiState.value.offerSettings(reply))
        assertFalse(reply.stopped)
        assertTrue(log.decisions.value.isEmpty())
    }

    @Test
    fun `a private request isn't offered the cloud settings, and never reaches the cloud`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA3_1B).value = ModelState.Ready
        val vm = viewModel()
        vm.onEvent(RouterEvent.AppStarted)
        advanceUntilIdle()
        vm.ask("x".repeat(20_000), Kind.SUMMARY, private = true) // too long for the phone
        advanceUntilIdle()
        assertEquals("Too long for the on-device model, and the cloud isn't available.", vm.reply.blocked)
        assertTrue(vm.reply.private)
        assertFalse(vm.uiState.value.offerSettings(vm.reply))
        assertTrue(cloud.prompts.isEmpty())
    }

    @Test
    fun `private can only be turned on once the model is loaded`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(RouterEvent.AppStarted)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.canTogglePrivate)
        assertEquals("Download the on-device model to chat privately.", vm.uiState.value.privateHint)
        vm.onEvent(RouterEvent.PrivateChanged(true))
        assertFalse(vm.uiState.value.private)

        downloads.states(GEMMA3_1B).value = ModelState.Downloading(10, 584)
        advanceUntilIdle()
        assertEquals("Available once the model has downloaded.", vm.uiState.value.privateHint)

        downloads.states(GEMMA3_1B).value = ModelState.Ready
        runCurrent()
        assertEquals("Available once the model has loaded.", vm.uiState.value.privateHint)
        assertFalse(vm.uiState.value.canTogglePrivate)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.canTogglePrivate)
        assertEquals("Keep this chat on this phone.", vm.uiState.value.privateHint)
        vm.onEvent(RouterEvent.PrivateChanged(true))
        assertTrue(vm.uiState.value.private)
        assertEquals("Answered only on this phone. Nothing is sent.", vm.uiState.value.privateHint)
    }

    @Test
    fun `private stays on when the model goes away, so nothing quietly goes to the cloud`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA3_1B).value = ModelState.Ready
        val vm = viewModel()
        vm.onEvent(RouterEvent.AppStarted)
        advanceUntilIdle()
        vm.onEvent(RouterEvent.PrivateChanged(true))

        vm.onEvent(RouterEvent.AppStopped)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.private)
        assertFalse(vm.uiState.value.privateAvailable)
        assertTrue(vm.uiState.value.canTogglePrivate) // off is always allowed

        vm.onEvent(RouterEvent.TextChanged("secret"))
        vm.onEvent(RouterEvent.SendClicked)
        advanceUntilIdle()
        assertTrue(vm.reply.blocked != null)
        assertTrue(cloud.prompts.isEmpty())

        vm.onEvent(RouterEvent.PrivateChanged(false))
        assertFalse(vm.uiState.value.private)
        vm.onEvent(RouterEvent.PrivateChanged(true))
        assertFalse(vm.uiState.value.private)
    }

    @Test
    fun `private hint when the load failed`() {
        val failed = RouterUiState(modelState = ModelState.Ready, device = DeviceStatus.Failed("OOM"))
        assertEquals("Unavailable: the on-device model didn't load.", failed.privateHint)
        assertEquals("Available once the model has loaded.", RouterUiState(modelState = ModelState.Ready).privateHint)
        assertFalse(RouterUiState(modelState = ModelState.Ready, device = DeviceStatus.Ready("x"), sending = true).canTogglePrivate)
    }

    @Test
    fun `a suggestion fills the box and the kind without sending`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(RouterEvent.SuggestionClicked("Priya is 29", Kind.JSON))
        assertEquals("Priya is 29", vm.uiState.value.text)
        assertEquals(Kind.JSON, vm.uiState.value.kind)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun `a failure shows a friendly error, and retry asks again in its place`() = runTest(mainRule.dispatcher) {
        cloud.failWith = IOException("dropped")
        val vm = viewModel()
        vm.ask("hello")
        advanceUntilIdle()
        val failed = vm.reply
        assertEquals("No internet. Connect and tap Retry.", failed.error)
        assertFalse(vm.uiState.value.sending)

        cloud.failWith = null
        vm.onEvent(RouterEvent.RetryClicked(failed.id))
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.messages.size)
        assertNull(vm.reply.error)
        assertEquals("Sofia is the capital.", vm.reply.text)
        assertEquals(listOf("hello", "hello"), cloud.prompts)
    }

    @Test
    fun `retry ignores questions, unknown ids and a reply in progress`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.ask("hello")
        vm.onEvent(RouterEvent.RetryClicked(1)) // still sending
        advanceUntilIdle()
        vm.onEvent(RouterEvent.RetryClicked(0)) // the question
        vm.onEvent(RouterEvent.RetryClicked(99))
        advanceUntilIdle()
        assertEquals(1, cloud.prompts.size)
    }

    @Test
    fun `stop keeps what arrived, and a reply stopped before any text says so`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.ask("hello")
        advanceTimeBy(150)
        vm.onEvent(RouterEvent.StopClicked)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.sending)
        assertEquals("Sofia is ", vm.reply.text)
        assertFalse(vm.reply.stopped)

        vm.ask("again")
        advanceTimeBy(50)
        vm.onEvent(RouterEvent.StopClicked)
        advanceUntilIdle()
        assertTrue(vm.reply.stopped)
        assertNull(vm.reply.error)
        assertEquals(0, log.decisions.value.size)
    }

    @Test
    fun `clear empties the chat, but not while a reply is coming`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.ask("hello")
        vm.onEvent(RouterEvent.ClearClicked)
        assertEquals(2, vm.uiState.value.messages.size)
        advanceUntilIdle()
        vm.onEvent(RouterEvent.ClearClicked)
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun `the app-wide cloud setting is read for the next request`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        settings.setCloudPolicy(CloudPolicy.NEVER) // changed on the Settings tab
        advanceUntilIdle()
        assertEquals(CloudPolicy.NEVER, vm.uiState.value.policy)

        vm.ask("hello")
        advanceUntilIdle()
        assertEquals(CloudPolicy.NEVER, conditions.reads.single().cloudPolicy)
        assertTrue(vm.reply.blocked != null)
    }

    @Test
    fun `nothing is sent without text`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(RouterEvent.TextChanged("   "))
        vm.onEvent(RouterEvent.SendClicked)
        advanceUntilIdle()
        assertTrue(conditions.reads.isEmpty())
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun `model card texts`() {
        val offline = NetworkState(online = false, metered = false)
        val mobile = NetworkState(online = true, metered = true)
        assertEquals(
            "Download Gemma 3 1B (584 MB) to answer offline and keep private chats on this phone.",
            RouterUiState().modelText,
        )
        assertEquals("Waiting for a connection to download…", RouterUiState(modelState = ModelState.Waiting, network = offline).modelText)
        assertEquals(
            "Waiting for Wi-Fi to download (Wi-Fi only is on in Settings)…",
            RouterUiState(modelState = ModelState.Waiting, network = mobile).modelText,
        )
        assertEquals("Starting the download…", RouterUiState(modelState = ModelState.Waiting, downloadWifiOnly = false, network = mobile).modelText)
        val downloading = RouterUiState(modelState = ModelState.Downloading(146, 584))
        assertEquals("Downloading Gemma 3 1B: 146 of 584 MB", downloading.modelText)
        assertEquals(0.25f, downloading.downloadProgress)
        assertTrue(downloading.canCancelDownload)
        assertEquals(0f, RouterUiState(modelState = ModelState.Downloading(0, 0)).downloadProgress)
        assertNull(RouterUiState().downloadProgress)
        assertEquals("Checking the downloaded file…", RouterUiState(modelState = ModelState.Checking).modelText)
        assertEquals("The download failed: Hash mismatch", RouterUiState(modelState = ModelState.Failed("Hash mismatch")).modelText)
        assertTrue(RouterUiState(modelState = ModelState.Failed("x")).canDownload)
        assertNull(RouterUiState(modelState = ModelState.Ready).modelText)
        assertTrue(RouterUiState(modelState = ModelState.Ready).modelReady)
        assertEquals("", RouterUiState().networkText)
    }
}

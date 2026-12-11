package com.task.a31daysandroidai.ui.localchat

import com.task.a31daysandroidai.data.models.ContextFullException
import com.task.a31daysandroidai.data.models.ModelLoadException
import com.task.a31daysandroidai.data.models.ModelMissingException
import com.task.a31daysandroidai.data.repository.localchat.FakeLocalLlmRepository
import com.task.a31daysandroidai.domain.usecase.localchat.CompactLocalChatUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.LoadLocalModelUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.NewLocalChatUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.ReleaseLocalModelUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.SendLocalMessageUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class LocalChatViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeLocalLlmRepository()
    private var clock = 0L

    private fun viewModel() = LocalChatViewModel(
        loadModel = LoadLocalModelUseCase(repository),
        newChat = NewLocalChatUseCase(repository),
        sendMessage = SendLocalMessageUseCase(repository) { clock.also { clock += 500 } },
        compactChat = CompactLocalChatUseCase(repository),
        releaseModel = ReleaseLocalModelUseCase(repository),
    )

    private val LocalChatViewModel.reply get() = uiState.value.messages.last() as LocalMessage.Model

    @Test
    fun `loads once and shows the backend`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(LocalChatEvent.LoadClicked)
        assertEquals(ModelStatus.Loading, vm.uiState.value.model)
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()

        assertEquals(ModelStatus.Loaded(repository.model), vm.uiState.value.model)
        assertEquals(1, repository.loads)
    }

    @Test
    fun `a missing file shows the adb command`() = runTest(mainRule.dispatcher) {
        repository.loadError = ModelMissingException(File("/data/files/gemma3-1b-it-int4.litertlm"))
        val vm = viewModel()
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()

        assertEquals(ModelStatus.Missing("adb push gemma3-1b-it-int4.litertlm /data/files/"), vm.uiState.value.model)
    }

    @Test
    fun `out of memory is a friendly message and Load can try again`() = runTest(mainRule.dispatcher) {
        repository.loadError = ModelLoadException(OutOfMemoryError())
        val vm = viewModel()
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()
        val failed = vm.uiState.value.model as ModelStatus.Failed
        assertTrue(failed.message.startsWith("Not enough free memory"))

        repository.loadError = null
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.model is ModelStatus.Loaded)
    }

    @Test
    fun `send is ignored until the model is loaded`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(LocalChatEvent.SendClicked("Hi"))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun `a reply streams in with its stats`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()

        vm.onEvent(LocalChatEvent.SendClicked("  Hi  "))
        assertTrue(vm.uiState.value.isStreaming)
        advanceUntilIdle()

        val messages = vm.uiState.value.messages
        assertEquals(LocalMessage.User(0, "Hi"), messages[0])
        assertEquals("Hello there", vm.reply.text)
        assertEquals(500L, vm.reply.stats!!.firstTokenMs)
        assertFalse(vm.uiState.value.isStreaming)
        assertEquals(listOf("Hi"), repository.sent)
    }

    @Test
    fun `Stop keeps the partial reply`() = runTest(mainRule.dispatcher) {
        repository.gate = CompletableDeferred()
        val vm = viewModel()
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()
        vm.onEvent(LocalChatEvent.SendClicked("Hi"))
        advanceUntilIdle()

        vm.onEvent(LocalChatEvent.StopClicked)
        advanceUntilIdle()

        assertEquals("Hello there", vm.reply.text)
        assertTrue(vm.reply.cancelled)
        assertNull(vm.reply.stats)
        assertTrue(vm.uiState.value.canSend)
    }

    @Test
    fun `New chat clears the list without reloading`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()
        vm.onEvent(LocalChatEvent.SendClicked("Hi"))
        advanceUntilIdle()

        vm.onEvent(LocalChatEvent.NewChatClicked)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.messages.isEmpty())
        assertEquals(listOf(emptyList<Any>()), repository.newChats)
        assertEquals(1, repository.loads)
    }

    @Test
    fun `a failed reply can be retried`() = runTest(mainRule.dispatcher) {
        repository.failWith = IllegalStateException("native error")
        val vm = viewModel()
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()
        vm.onEvent(LocalChatEvent.SendClicked("Hi"))
        advanceUntilIdle()
        assertTrue(vm.reply.failed)
        assertEquals("The model stopped before finishing. Tap Retry.", vm.uiState.value.error)

        repository.failWith = null
        vm.onEvent(LocalChatEvent.RetryClicked)
        advanceUntilIdle()
        assertNull(vm.uiState.value.error)
        assertEquals(listOf("Hi", "Hi"), repository.sent)
    }

    private fun kotlinx.coroutines.test.TestScope.chatWithTwoExchanges(): LocalChatViewModel {
        val vm = viewModel()
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()
        vm.onEvent(LocalChatEvent.SendClicked("One"))
        advanceUntilIdle()
        vm.onEvent(LocalChatEvent.SendClicked("Two"))
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `a full context shows the card and keeps the message`() = runTest(mainRule.dispatcher) {
        val vm = chatWithTwoExchanges()
        repository.failOnce = ContextFullException(2_752, 1_401, 4_096)

        vm.onEvent(LocalChatEvent.SendClicked("Three"))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(ContextFull(2_752, 1_401, 4_096), state.contextFull)
        assertEquals("Three", (state.messages.last() as LocalMessage.User).text)
        assertFalse(state.canSend)
        assertNull(state.error)
    }

    @Test
    fun `Compact summarises, keeps the last exchange and sends the message again`() = runTest(mainRule.dispatcher) {
        val vm = chatWithTwoExchanges()
        repository.failOnce = ContextFullException(2_752, 1_401, 4_096)
        vm.onEvent(LocalChatEvent.SendClicked("Three"))
        advanceUntilIdle()

        vm.onEvent(LocalChatEvent.CompactClicked)
        assertTrue(vm.uiState.value.compacting)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.compacting)
        assertNull(state.contextFull)
        assertEquals(LocalMessage.Summary::class, state.messages.first()::class)
        assertEquals(
            listOf("Two", "Hello there", "Three", "Hello there"),
            state.messages.drop(1).map { (it as? LocalMessage.User)?.text ?: (it as LocalMessage.Model).text },
        )
        assertEquals("User: One\nAssistant: Hello there", repository.transcripts.single())
        assertEquals(listOf("One", "Two", "Three", "Three"), repository.sent)
    }

    @Test
    fun `Start new chat clears the history and sends the message again`() = runTest(mainRule.dispatcher) {
        val vm = chatWithTwoExchanges()
        repository.failOnce = ContextFullException(2_752, 1_401, 4_096)
        vm.onEvent(LocalChatEvent.SendClicked("Three"))
        advanceUntilIdle()

        vm.onEvent(LocalChatEvent.StartFreshClicked)
        advanceUntilIdle()

        val messages = vm.uiState.value.messages
        assertEquals(2, messages.size)
        assertEquals("Three", (messages[0] as LocalMessage.User).text)
        assertEquals("Hello there", (messages[1] as LocalMessage.Model).text)
        assertEquals(listOf(emptyList<Any>()), repository.newChats)
        assertNull(vm.uiState.value.contextFull)
    }

    @Test
    fun `a failed compaction offers only a new chat`() = runTest(mainRule.dispatcher) {
        val vm = chatWithTwoExchanges()
        repository.failOnce = ContextFullException(2_752, 1_401, 4_096)
        repository.summarizeError = IllegalStateException("boom")
        vm.onEvent(LocalChatEvent.SendClicked("Three"))
        advanceUntilIdle()

        vm.onEvent(LocalChatEvent.CompactClicked)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.contextFull!!.compactFailed)
        assertFalse(vm.uiState.value.compacting)
    }

    @Test
    fun `a message too long for any chat can only be dismissed`() = runTest(mainRule.dispatcher) {
        val vm = chatWithTwoExchanges()
        repository.failOnce = ContextFullException(100, 3_900, 4_096)
        vm.onEvent(LocalChatEvent.SendClicked("Huge"))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.contextFull!!.messageTooLong)

        vm.onEvent(LocalChatEvent.CompactClicked) // ignored: compacting can't help
        advanceUntilIdle()
        assertTrue(repository.transcripts.isEmpty())

        vm.onEvent(LocalChatEvent.DismissContextFullClicked)
        assertNull(vm.uiState.value.contextFull)
        assertEquals(4, vm.uiState.value.messages.size)
        assertTrue(vm.uiState.value.canSend)
    }
}

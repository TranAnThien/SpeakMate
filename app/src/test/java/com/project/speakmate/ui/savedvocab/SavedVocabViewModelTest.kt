package com.project.speakmate.ui.savedvocab

import com.project.speakmate.domain.model.LearningExample
import com.project.speakmate.domain.model.PronunciationPlaybackState
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.domain.model.SavedVocabularyIdentity
import com.project.speakmate.domain.model.SavedVocabularySnapshot
import com.project.speakmate.domain.model.VocabularyItem
import com.project.speakmate.domain.repository.PronunciationRepository
import com.project.speakmate.domain.repository.SavedVocabularyRepository
import com.project.speakmate.domain.rules.SavedVocabularyRules
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.ui.profile.savedvocab.SavedVocabViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Clock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SavedVocabViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val clock = Clock.systemUTC()
    private val fakeVocabFlow = MutableStateFlow<List<VocabularyItem>>(emptyList())
    private lateinit var repository: SavedVocabularyRepository
    private lateinit var pronunciationRepository: PronunciationRepository
    private lateinit var viewModel: SavedVocabViewModel

    private fun makeItem(word: String, mean: String, pos: String = "noun") =
        VocabularyItem(word = word, mean = mean, phonetic = "", partOfSpeech = pos, example = LearningExample("", ""))

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        every { repository.observeSavedVocabularies() } returns fakeVocabFlow
        every { repository.observeSavedVocabularySnapshot() } answers {
            repository.observeSavedVocabularies().map { SavedVocabularySnapshot(items = it) }
        }
        pronunciationRepository = mockk(relaxed = true)
        every { pronunciationRepository.playback } returns MutableStateFlow(PronunciationPlaybackState())
        viewModel =
            SavedVocabViewModel(
                savedVocabularyRepository = repository,
                pronunciationRepository = pronunciationRepository,
                authRepository = authRepository
            )
    }

    @Test
    fun initialUiStateHasIsLoadingTrueBeforeFirstEmission() {
        every { repository.observeSavedVocabularies() } returns emptyFlow()
        val pending =
            SavedVocabViewModel(
                savedVocabularyRepository = repository,
                pronunciationRepository = pronunciationRepository,
                authRepository = authRepository
            )
        assertTrue(pending.uiState.value.isLoading)
    }

    @Test
    fun uiStateIsLoadingFalseAfterFirstVocabEmission() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.emit(emptyList())
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun uiStateIsEmptyTrueWhenListIsEmptyAndNotLoading() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.emit(emptyList())
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.filteredVocabularies.isEmpty())
    }

    @Test
    fun updateSearchQueryFiltersByWordCaseInsensitive() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.emit(
            listOf(
                makeItem("resilience", "sự kiên cường"),
                makeItem("ubiquitous", "có mặt khắp nơi"),
                makeItem("implement", "triển khai")
            )
        )
        advanceUntilIdle()

        viewModel.updateSearchQuery("RESIL")
        advanceUntilIdle()

        val filtered = viewModel.uiState.value.filteredVocabularies
        assertEquals(1, filtered.size)
        assertEquals("resilience", filtered.first().word)
    }

    @Test
    fun updateSearchQueryFiltersByMeanCaseInsensitive() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.emit(listOf(makeItem("resilience", "sự kiên cường"), makeItem("ubiquitous", "có mặt khắp nơi")))
        advanceUntilIdle()

        viewModel.updateSearchQuery("kiên cường")
        advanceUntilIdle()

        val filtered = viewModel.uiState.value.filteredVocabularies
        assertEquals(1, filtered.size)
        assertEquals("resilience", filtered.first().word)
    }

    @Test
    fun blankSearchQueryShowsAllVocabularies() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val items = listOf(makeItem("a", "alpha"), makeItem("b", "beta"))
        fakeVocabFlow.emit(items)
        advanceUntilIdle()

        viewModel.updateSearchQuery("a")
        advanceUntilIdle()
        viewModel.updateSearchQuery("")
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.filteredVocabularies.size)
    }

    @Test
    fun searchWithNoMatchReturnsEmptyFilteredList() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.emit(listOf(makeItem("resilience", "sự kiên cường")))
        advanceUntilIdle()

        viewModel.updateSearchQuery("xyz999")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.filteredVocabularies.isEmpty())
    }

    @Test
    fun removeVocabularyCallsRepositoryWithCorrectKeyPair() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.value = listOf(makeItem("test", "meaning"))
        advanceUntilIdle()
        coEvery {
            repository.removeVocabularies("user-1", listOf(SavedVocabularyRules.getIdentity("test", "noun")))
        } returns Result.success(Unit)

        viewModel.removeVocabulary("test", "noun")
        advanceUntilIdle()

        coVerify(exactly = 1) {
            repository.removeVocabularies("user-1", listOf(SavedVocabularyRules.getIdentity("test", "noun")))
        }
    }

    @Test
    fun removeVocabularySetsErrorMessageOnFailure() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.value = listOf(makeItem("test", "meaning"), makeItem(word = "x", mean = "meaning", pos = "y"))
        advanceUntilIdle()
        coEvery { repository.removeVocabularies(any(), any()) } returns Result.failure(Exception("Firestore error"))

        viewModel.removeVocabulary("test", "noun")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasDeleteError)
    }

    @Test
    fun clearErrorResetsErrorToNull() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.value = listOf(makeItem("test", "meaning"), makeItem(word = "x", mean = "meaning", pos = "y"))
        advanceUntilIdle()
        coEvery { repository.removeVocabularies(any(), any()) } returns Result.failure(Exception("err"))

        viewModel.removeVocabulary("x", "y")
        advanceUntilIdle()
        viewModel.clearError()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasDeleteError)
    }

    @Test
    fun playsTheSameWordOnEachTap() {
        viewModel.playWord("resilience")
        viewModel.playWord("resilience")
        verify(exactly = 2) { pronunciationRepository.playText("resilience") }
    }

    @Test
    fun failedListenerShowsErrorAndRetryStartsANewCollection() = runTest {
        every { repository.observeSavedVocabularies() } returns flow { throw IllegalStateException() }
        viewModel.retry()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasLoadError)
        every { repository.observeSavedVocabularies() } returns fakeVocabFlow
        viewModel.retry()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.hasLoadError)
        assertTrue(viewModel.uiState.value.filteredVocabularies.isEmpty())
    }

    @Test
    fun playWordStopsWhenAlreadyPlayingSameWord() = runTest {
        val playbackFlow = MutableStateFlow(PronunciationPlaybackState())
        every { pronunciationRepository.playback } returns playbackFlow
        val customViewModel =
            SavedVocabViewModel(
                savedVocabularyRepository = repository,
                pronunciationRepository = pronunciationRepository,
                authRepository = authRepository
            )
        advanceUntilIdle()

        customViewModel.playWord("receipt", "noun")
        playbackFlow.value = PronunciationPlaybackState(text = "receipt", status = PronunciationState.PLAYING)
        advanceUntilIdle()

        customViewModel.playWord("receipt", "noun")
        advanceUntilIdle()

        verify(exactly = 1) { pronunciationRepository.playText("receipt") }
        verify(atLeast = 1) { pronunciationRepository.stop() }
        assertEquals(null, customViewModel.uiState.value.pronunciationIdentity)
    }

    @Test
    fun retryDeleteRetriesFailedDeletionAndRemovesItemOnSuccess() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.value = listOf(makeItem("receipt", "hóa đơn"))
        advanceUntilIdle()
        coEvery {
            repository.removeVocabularies("user-1", listOf(SavedVocabularyRules.getIdentity("receipt", "noun")))
        } returnsMany listOf(
            Result.failure(IllegalStateException("network")),
            Result.success(Unit)
        )

        viewModel.removeVocabulary("receipt", "noun")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasDeleteError)
        assertEquals(SavedVocabularyRules.getIdentity("receipt", "noun"), viewModel.uiState.value.failedDeletionIdentity)
        assertEquals(1, viewModel.uiState.value.visibleCount)

        viewModel.retryDelete()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasDeleteError)
        assertEquals(null, viewModel.uiState.value.failedDeletionIdentity)
        assertEquals(0, viewModel.uiState.value.visibleCount)
    }

    @Test
    fun whitespaceOnlySearchQueryShowsAllVisibleItems() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        fakeVocabFlow.emit(listOf(makeItem("receipt", "hóa đơn"), makeItem("order", "đặt món")))
        advanceUntilIdle()

        viewModel.updateSearchQuery("   ")
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.filteredVocabularies.size)
    }

    @Test
    fun unreadableSnapshotSetsAllAndPartialUnreadableFlags() = runTest {
        val snapshotFlow = MutableStateFlow(SavedVocabularySnapshot(items = emptyList(), unreadableCount = 3))
        every { repository.observeSavedVocabularySnapshot() } returns snapshotFlow
        val customViewModel =
            SavedVocabViewModel(
                savedVocabularyRepository = repository,
                pronunciationRepository = pronunciationRepository,
                authRepository = authRepository
            )
        advanceUntilIdle()

        assertTrue(customViewModel.uiState.value.isAllRecordsUnreadable)
        assertFalse(customViewModel.uiState.value.hasPartialUnreadableRecords)

        snapshotFlow.value = SavedVocabularySnapshot(items = listOf(makeItem("receipt", "hóa đơn")), unreadableCount = 1)
        advanceUntilIdle()

        assertFalse(customViewModel.uiState.value.isAllRecordsUnreadable)
        assertTrue(customViewModel.uiState.value.hasPartialUnreadableRecords)
        assertEquals(1, customViewModel.uiState.value.unreadableCount)
    }

    @Test
    fun concurrentFailedDeletesTrackIndependentErrorsAndAllowPerItemDismissAndRetry() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val gate1 = CompletableDeferred<Unit>()
        val gate2 = CompletableDeferred<Unit>()
        val id1 = SavedVocabularyRules.getIdentity("receipt", "noun")
        val id2 = SavedVocabularyRules.getIdentity("order", "verb")
        fakeVocabFlow.value = listOf(makeItem("receipt", "hóa đơn", "noun"), makeItem("order", "đặt món", "verb"))
        advanceUntilIdle()

        coEvery { repository.removeVocabularies("user-1", listOf(id1)) } coAnswers {
            gate1.await()
            Result.failure(IllegalStateException("fail 1"))
        }
        coEvery { repository.removeVocabularies("user-1", listOf(id2)) } coAnswers {
            gate2.await()
            Result.failure(IllegalStateException("fail 2"))
        }

        viewModel.removeVocabulary("receipt", "noun")
        viewModel.removeVocabulary("order", "verb")
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.deletingCount)
        assertEquals(listOf(id1, id2), viewModel.uiState.value.deletingIdentities)

        gate1.complete(Unit)
        gate2.complete(Unit)
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.deletingCount)
        assertEquals(listOf(id1, id2), viewModel.uiState.value.failedDeletions)
        assertTrue(viewModel.uiState.value.hasDeleteError)

        viewModel.dismissDeleteError(id1)
        assertEquals(listOf(id2), viewModel.uiState.value.failedDeletions)

        coEvery { repository.removeVocabularies("user-1", listOf(id2)) } returns Result.success(Unit)
        viewModel.retryDelete(id2)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.failedDeletions.isEmpty())
        assertFalse(viewModel.uiState.value.hasDeleteError)
        assertEquals(1, viewModel.uiState.value.visibleCount)
    }

    @Test
    fun newlySavedWordIsDetectedAfterInitialLoadAndClearedOnSearch() = runTest {
        val initialFlow = MutableStateFlow(listOf(makeItem("receipt", "hóa đơn")))
        every { repository.observeSavedVocabularySnapshot() } answers {
            initialFlow.map { SavedVocabularySnapshot(items = it) }
        }
        val customViewModel =
            SavedVocabViewModel(
                savedVocabularyRepository = repository,
                pronunciationRepository = pronunciationRepository,
                authRepository = authRepository
            )
        advanceUntilIdle()
        assertEquals(null, customViewModel.uiState.value.newlySavedWord)

        initialFlow.value = listOf(makeItem("large", "lớn"), makeItem("receipt", "hóa đơn"))
        advanceUntilIdle()
        assertEquals("large", customViewModel.uiState.value.newlySavedWord)

        customViewModel.updateSearchQuery("la")
        advanceUntilIdle()
        assertEquals(null, customViewModel.uiState.value.newlySavedWord)
    }

    @Test
    fun depletedByDeleteInCurrentSearchIsSetOnlyWhenMatchingItemsAreAllDeleted() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val receiptId = SavedVocabularyRules.getIdentity("receipt", "noun")
        fakeVocabFlow.value = listOf(makeItem("receipt", "hóa đơn"), makeItem("order", "đặt món"))
        advanceUntilIdle()

        viewModel.updateSearchQuery("xyz")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isDepletedByDeleteInCurrentSearch)

        viewModel.updateSearchQuery("re")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredVocabularies.size)
        assertFalse(viewModel.uiState.value.isDepletedByDeleteInCurrentSearch)

        coEvery { repository.removeVocabularies("user-1", listOf(receiptId)) } returns Result.success(Unit)
        viewModel.removeVocabulary("receipt", "noun")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.filteredVocabularies.isEmpty())
        assertTrue(viewModel.uiState.value.isDepletedByDeleteInCurrentSearch)
        assertEquals("re", viewModel.uiState.value.searchQuery)

        viewModel.updateSearchQuery("res")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isDepletedByDeleteInCurrentSearch)
    }

    @Test
    fun failedDeleteInCurrentSearchRestoresItemAndClearsDepletedFlag() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val receiptId = SavedVocabularyRules.getIdentity("receipt", "noun")
        fakeVocabFlow.value = listOf(makeItem("receipt", "hóa đơn"))
        advanceUntilIdle()

        viewModel.updateSearchQuery("re")
        advanceUntilIdle()
        coEvery { repository.removeVocabularies("user-1", listOf(receiptId)) } returns Result.failure(IllegalStateException("fail"))

        viewModel.removeVocabulary("receipt", "noun")
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filteredVocabularies.size)
        assertFalse(viewModel.uiState.value.isDepletedByDeleteInCurrentSearch)
        assertEquals(listOf(receiptId), viewModel.uiState.value.failedDeletions)
    }

    @Test
    fun switchingToAnotherWordStopsPreviousPlaybackAndIgnoresStaleCallbacks() = runTest {
        val playbackFlow = MutableStateFlow(PronunciationPlaybackState())
        every { pronunciationRepository.playback } returns playbackFlow
        val customViewModel =
            SavedVocabViewModel(
                savedVocabularyRepository = repository,
                pronunciationRepository = pronunciationRepository,
                authRepository = authRepository
            )
        advanceUntilIdle()

        customViewModel.playWord("receipt", "noun")
        playbackFlow.value = PronunciationPlaybackState(text = "receipt", status = PronunciationState.PLAYING)
        advanceUntilIdle()
        assertEquals(SavedVocabularyRules.getIdentity("receipt", "noun"), customViewModel.uiState.value.pronunciationIdentity)
        assertEquals(PronunciationState.PLAYING, customViewModel.uiState.value.playback.status)

        customViewModel.playWord("upgrade", "verb")
        advanceUntilIdle()
        verify(atLeast = 1) { pronunciationRepository.stop() }
        verify(exactly = 1) { pronunciationRepository.playText("upgrade") }
        assertEquals(SavedVocabularyRules.getIdentity("upgrade", "verb"), customViewModel.uiState.value.pronunciationIdentity)

        // Stale callback from old word should not overwrite new word state
        playbackFlow.value = PronunciationPlaybackState(text = "receipt", status = PronunciationState.FAILED)
        advanceUntilIdle()
        assertEquals(PronunciationState.IDLE, customViewModel.uiState.value.playback.status)

        playbackFlow.value = PronunciationPlaybackState(text = "upgrade", status = PronunciationState.LOADING)
        advanceUntilIdle()
        assertEquals("upgrade", customViewModel.uiState.value.playback.text)
        assertEquals(PronunciationState.LOADING, customViewModel.uiState.value.playback.status)
    }

    @Test
    fun removingWordAndLeavingScreenStopActivePronunciation() = runTest {
        val playbackFlow = MutableStateFlow(PronunciationPlaybackState())
        every { pronunciationRepository.playback } returns playbackFlow
        val customViewModel =
            SavedVocabViewModel(
                savedVocabularyRepository = repository,
                pronunciationRepository = pronunciationRepository,
                authRepository = authRepository
            )
        fakeVocabFlow.value = listOf(makeItem("receipt", "hóa đơn"), makeItem("upgrade", "nâng cấp"))
        advanceUntilIdle()

        customViewModel.playWord("receipt", "noun")
        playbackFlow.value = PronunciationPlaybackState(text = "receipt", status = PronunciationState.PLAYING)
        advanceUntilIdle()

        coEvery {
            repository.removeVocabularies("user-1", listOf(SavedVocabularyRules.getIdentity("receipt", "noun")))
        } returns Result.success(Unit)
        customViewModel.removeVocabulary("receipt", "noun")
        advanceUntilIdle()

        verify(atLeast = 1) { pronunciationRepository.stop() }
        assertEquals(null, customViewModel.uiState.value.pronunciationIdentity)
        assertEquals(PronunciationState.IDLE, customViewModel.uiState.value.playback.status)

        customViewModel.playWord("upgrade", "noun")
        playbackFlow.value = PronunciationPlaybackState(text = "upgrade", status = PronunciationState.LOADING)
        advanceUntilIdle()
        customViewModel.leaveScreen()
        advanceUntilIdle()

        assertEquals(null, customViewModel.uiState.value.pronunciationIdentity)
        assertEquals(PronunciationState.IDLE, customViewModel.uiState.value.playback.status)
    }
}

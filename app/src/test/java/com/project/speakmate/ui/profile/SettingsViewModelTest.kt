package com.project.speakmate.ui.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.project.speakmate.domain.model.AppLanguage
import com.project.speakmate.domain.model.PracticeCompletionStatus
import com.project.speakmate.domain.model.PracticeType
import com.project.speakmate.domain.model.PendingPracticeCompletion
import com.project.speakmate.domain.repository.AppLanguageRepository
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.ui.profile.state.SettingsDialog
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    companion object {
        private const val VIEW_MODEL_KEY = "settings"
    }

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())
    private val store = ViewModelStore()
    private val completions = mockk<PracticeCompletionRepository>()
    private val languages = mockk<AppLanguageRepository>()

    @After
    fun clear() { store.clear() }

    @Test
    fun retryRestartsPendingObserverAfterFailure() = runTest {
        var subscriptions = 0
        every { completions.observePendingCompletions() } answers {
            flow {
                subscriptions++
                if (subscriptions == 1) throw IllegalStateException()
                emit(emptyList())
            }
        }
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.retry()
        advanceUntilIdle()
        viewModel.requestSignOut()
        assertEquals(2, subscriptions)
        assertEquals(0, viewModel.uiState.value.pendingCompletionCount)
    }

    @Test
    fun successfulLanguageSaveRequestsActivityRecreation() = runTest {
        every { completions.observePendingCompletions() } returns flowOf(emptyList())
        coEvery { languages.saveLanguage(AppLanguage.ENGLISH) } returns Result.success(Unit)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.showLanguageNotice()
        viewModel.changeLanguage(AppLanguage.ENGLISH)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isRecreateRequired)
        assertEquals(AppLanguage.ENGLISH, viewModel.uiState.value.selectedLanguage)
        viewModel.changeLanguage(AppLanguage.VIETNAMESE)
        advanceUntilIdle()
        assertEquals(AppLanguage.ENGLISH, viewModel.uiState.value.selectedLanguage)
        assertTrue(viewModel.consumeRecreateRequired())
        assertFalse(viewModel.uiState.value.isRecreateRequired)
        assertFalse(viewModel.consumeRecreateRequired())
    }

    @Test
    fun failedLanguageSaveKeepsTheLanguageAndDoesNotRecreate() = runTest {
        every { completions.observePendingCompletions() } returns flowOf(emptyList())
        coEvery { languages.saveLanguage(AppLanguage.ENGLISH) } returns Result.failure(IllegalStateException())
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.showLanguageNotice()
        viewModel.changeLanguage(AppLanguage.ENGLISH)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isLanguageSaveFailed)
        assertEquals(AppLanguage.ENGLISH, viewModel.uiState.value.failedLanguage)
        assertEquals(AppLanguage.VIETNAMESE, viewModel.uiState.value.selectedLanguage)
        assertFalse(viewModel.uiState.value.isRecreateRequired)
        assertFalse(viewModel.consumeRecreateRequired())
    }

    @Test
    fun retrySaveLanguageRetriesFailedSelectionAndRequestsRecreation() = runTest {
        every { completions.observePendingCompletions() } returns flowOf(emptyList())
        coEvery { languages.saveLanguage(AppLanguage.ENGLISH) } returnsMany listOf(
            Result.failure(IllegalStateException()),
            Result.success(Unit)
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showLanguageNotice()
        viewModel.changeLanguage(AppLanguage.ENGLISH)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isLanguageSaveFailed)
        assertEquals(AppLanguage.ENGLISH, viewModel.uiState.value.failedLanguage)

        viewModel.retrySaveLanguage()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLanguageSaveFailed)
        assertNull(viewModel.uiState.value.failedLanguage)
        assertEquals(AppLanguage.ENGLISH, viewModel.uiState.value.selectedLanguage)
        assertTrue(viewModel.uiState.value.isRecreateRequired)
    }

    @Test
    fun confirmSignOutTracksPreviousCountWhenPendingSessionsIncreaseWhileDialogIsOpen() = runTest {
        val pendingFlow = MutableStateFlow(listOf(pending("a1")))
        every { completions.observePendingCompletions() } returns pendingFlow
        val auth = FakeAuthRepository()
        val viewModel = createViewModel(auth = auth)
        advanceUntilIdle()

        viewModel.requestSignOut()
        assertEquals(1, viewModel.uiState.value.pendingCompletionCount)
        assertNull(viewModel.uiState.value.previousPendingCompletionCount)

        pendingFlow.value = listOf(pending("a1"), pending("a2"), pending("a3"))
        advanceUntilIdle()

        viewModel.confirmSignOut()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSignOutConfirmationVisible)
        assertEquals(1, viewModel.uiState.value.previousPendingCompletionCount)
        assertEquals(3, viewModel.uiState.value.pendingCompletionCount)
        assertEquals("user-1", auth.signedInUserId.value)

        viewModel.confirmSignOut()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSignOutConfirmationVisible)
        assertNull(auth.signedInUserId.value)
    }

    @Test
    fun retrySignOutRetriesFailedSignOutAndClearsErrorOnSuccess() = runTest {
        every { completions.observePendingCompletions() } returns flowOf(emptyList())
        val auth = object : AuthRepository by FakeAuthRepository() {
            var shouldFail = true
            var signedOutCalls = 0
            override suspend fun signOut(): Result<Unit> {
                signedOutCalls++
                return if (shouldFail) Result.failure(IllegalStateException("network")) else Result.success(Unit)
            }
        }
        val viewModel = createViewModel(auth = auth)
        advanceUntilIdle()

        viewModel.requestSignOut()
        viewModel.confirmSignOut()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSignOutFailed)
        assertFalse(viewModel.uiState.value.isSigningOut)
        assertEquals(1, auth.signedOutCalls)

        auth.shouldFail = false
        viewModel.retrySignOut()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSignOutFailed)
        assertFalse(viewModel.uiState.value.isSigningOut)
        assertEquals(2, auth.signedOutCalls)
    }

    @Test
    fun retrySignOutReopensConfirmationIfPendingSessionsIncreasedBeforeRetry() = runTest {
        val pendingFlow = MutableStateFlow(emptyList<PendingPracticeCompletion>())
        every { completions.observePendingCompletions() } returns pendingFlow
        val auth = object : AuthRepository by FakeAuthRepository() {
            override suspend fun signOut(): Result<Unit> = Result.failure(IllegalStateException("network"))
        }
        val viewModel = createViewModel(auth = auth)
        advanceUntilIdle()

        viewModel.requestSignOut()
        viewModel.confirmSignOut()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isSignOutFailed)

        pendingFlow.value = listOf(pending("a1"))
        advanceUntilIdle()

        viewModel.retrySignOut()
        advanceUntilIdle()

        assertEquals(SettingsDialog.SignOutConfirmation, viewModel.uiState.value.activeDialog)
        assertFalse(viewModel.uiState.value.isSignOutFailed)
        assertEquals(0, viewModel.uiState.value.previousPendingCompletionCount)
        assertEquals(1, viewModel.uiState.value.pendingCompletionCount)
    }

    private fun createViewModel(auth: AuthRepository = FakeAuthRepository()): SettingsViewModel {
        every { languages.observeLanguage() } returns flowOf(AppLanguage.VIETNAMESE)
        return SettingsViewModel(auth, SavedStateHandle(), completions, languages).also {
            store.put(VIEW_MODEL_KEY, it)
        }
    }

    private fun pending(attemptId: String) =
        PendingPracticeCompletion(
            attemptId = attemptId,
            practiceType = PracticeType.FREE_PRACTICE,
            scenarioTitle = "Coffee",
            startedAtEpochMillis = 1_000L,
            status = PracticeCompletionStatus.SAVE_FAILED
        )

    @Test
    fun signOutUserChangeResetPreservesSelectedLanguage() = runTest {
        val auth = FakeAuthRepository("user-1")
        every { completions.observePendingCompletions() } returns flowOf(emptyList())
        every { languages.observeLanguage() } returns flowOf(AppLanguage.ENGLISH)
        val viewModel = SettingsViewModel(auth, SavedStateHandle(), completions, languages).also {
            store.put(VIEW_MODEL_KEY, it)
        }
        advanceUntilIdle()
        viewModel.requestSignOut()
        auth.signedInUserId.value = "user-2"
        viewModel.confirmSignOut()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AppLanguage.ENGLISH, state.selectedLanguage)
        assertFalse(state.isLanguageLoading)
        assertFalse(state.isSigningOut)
        assertFalse(state.isSignOutFailed)
    }
}

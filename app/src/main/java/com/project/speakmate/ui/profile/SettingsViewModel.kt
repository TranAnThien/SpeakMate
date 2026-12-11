package com.project.speakmate.ui.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.speakmate.domain.model.AppLanguage
import com.project.speakmate.domain.repository.AppLanguageRepository
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.ui.components.dialog.LegalDocument
import com.project.speakmate.ui.profile.state.SettingsDialog
import com.project.speakmate.ui.profile.state.SettingsUiState
import com.project.speakmate.utils.extension.defaultFalse
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel
@Inject
constructor(
    private val authRepository: AuthRepository,
    private val savedStateHandle: SavedStateHandle,
    private val completionRepository: PracticeCompletionRepository,
    private val languageRepository: AppLanguageRepository
) : ViewModel() {
    companion object {
        private const val SIGN_OUT_CONFIRMATION = "sign_out_confirmation"
        private const val SIGN_OUT_USER_ID = "sign_out_user_id"
        private const val SIGN_OUT_PENDING_COUNT = "sign_out_pending_count"
        private const val SIGN_OUT_PREVIOUS_PENDING_COUNT = "sign_out_previous_pending_count"
        private const val LANGUAGE_SELECTION = "language_selection"
    }

    private val _uiState =
        MutableStateFlow(
            SettingsUiState(
                activeDialog =
                    when {
                        savedStateHandle.get<Boolean>(LANGUAGE_SELECTION).defaultFalse() ->
                            SettingsDialog.LanguageSelection
                        savedStateHandle.get<Boolean>(SIGN_OUT_CONFIRMATION).defaultFalse() ->
                            SettingsDialog.SignOutConfirmation
                        else -> null
                    },
                pendingCompletionCount = savedStateHandle.get<Int>(SIGN_OUT_PENDING_COUNT),
                previousPendingCompletionCount = savedStateHandle.get<Int>(SIGN_OUT_PREVIOUS_PENDING_COUNT)
            )
        )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
    private var pendingCompletionUserId: String? = null
    private var latestPendingCompletionCount: Int? = null
    private var languageJob: Job? = null
    private var pendingJob: Job? = null
    private var hasPendingObserverError = false
    private var lastConfirmedPendingCount: Int? = null

    init {
        retryLanguage()
        observePendingCompletions()
    }

    private fun observePendingCompletions() {
        pendingJob?.cancel()
        hasPendingObserverError = false
        pendingJob =
            viewModelScope.launch {
                try {
                    authRepository.observeSignedInUserId().distinctUntilChanged().collectLatest { uid ->
                        try {
                            updatePendingCount(uid = uid, count = null)
                            if (uid != null)
                                completionRepository.observePendingCompletions().collect { pending ->
                                    val count =
                                        if (authRepository.requireCurrentUserId() == uid)
                                            pending.distinctBy { it.attemptId }.size
                                        else null
                                    updatePendingCount(uid, count)
                                }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            showPendingObserverError()
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    showPendingObserverError()
                }
            }
    }

    private fun updatePendingCount(uid: String?, count: Int?) {
        pendingCompletionUserId = uid
        latestPendingCompletionCount = count
        val isConfirmationForCurrentUser = uid != null && uid == savedStateHandle.get<String>(SIGN_OUT_USER_ID)
        if (!isConfirmationForCurrentUser) savedStateHandle[SIGN_OUT_CONFIRMATION] = false
        _uiState.update {
            val isConfirmationVisible = it.isSignOutConfirmationVisible && isConfirmationForCurrentUser
            it.copy(
                activeDialog =
                    if (isConfirmationVisible) SettingsDialog.SignOutConfirmation
                    else it.activeDialog.takeUnless { dialog -> dialog == SettingsDialog.SignOutConfirmation },
                pendingCompletionCount = if (isConfirmationVisible) it.pendingCompletionCount else count
            )
        }
    }

    private fun showPendingObserverError() {
        hasPendingObserverError = true
        pendingCompletionUserId = null
        latestPendingCompletionCount = null
        _uiState.update { if (it.isSignOutConfirmationVisible) it else it.copy(pendingCompletionCount = null) }
    }

    fun retry() {
        if (hasPendingObserverError || pendingJob?.isActive != true) observePendingCompletions()
    }

    fun showLanguageNotice() {
        if (_uiState.value.isSigningOut) return
        savedStateHandle[SIGN_OUT_CONFIRMATION] = false
        savedStateHandle[SIGN_OUT_PREVIOUS_PENDING_COUNT] = null
        savedStateHandle[LANGUAGE_SELECTION] = true
        _uiState.update {
            it.copy(
                activeDialog = SettingsDialog.LanguageSelection,
                isLanguageSaveFailed = false,
                failedLanguage = null
            )
        }
    }

    fun hideLanguageSelection() {
        if (_uiState.value.isLanguageSaving) return
        savedStateHandle[LANGUAGE_SELECTION] = false
        _uiState.update {
            it.copy(
                activeDialog = null,
                isLanguageSaveFailed = false,
                failedLanguage = null
            )
        }
    }

    fun retryLanguage() {
        languageJob?.cancel()
        _uiState.update { it.copy(isLanguageLoading = true, hasLanguageLoadError = false) }
        languageJob =
            viewModelScope.launch {
                try {
                    languageRepository.observeLanguage().collect { language ->
                        _uiState.update {
                            it.copy(
                                selectedLanguage = language,
                                isLanguageLoading = false,
                                hasLanguageLoadError = false
                            )
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    _uiState.update { it.copy(isLanguageLoading = false, hasLanguageLoadError = true) }
                }
            }
    }

    fun changeLanguage(language: AppLanguage) {
        val state = _uiState.value
        if (state.isSigningOut ||
            state.isLanguageSaving ||
            state.isRecreateRequired ||
            state.isLanguageLoading ||
            state.hasLanguageLoadError ||
            !state.isLanguageSelectionVisible ||
            state.selectedLanguage == language)
            return
        _uiState.update {
            it.copy(
                isLanguageSaving = true,
                isLanguageSaveFailed = false,
                failedLanguage = null
            )
        }
        viewModelScope.launch {
            try {
                languageRepository.saveLanguage(language).getOrThrow()
                _uiState.update {
                    it.copy(
                        selectedLanguage = language,
                        isLanguageSaving = false,
                        isLanguageSaveFailed = false,
                        failedLanguage = null,
                        isRecreateRequired = true
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLanguageSaving = false,
                        isLanguageSaveFailed = true,
                        failedLanguage = language
                    )
                }
            } finally {
                _uiState.update { it.copy(isLanguageSaving = false) }
            }
        }
    }

    fun retrySaveLanguage() {
        val state = _uiState.value
        if (!state.isLanguageSaveFailed) return
        val target = state.failedLanguage ?: return
        changeLanguage(target)
    }

    fun consumeRecreateRequired(): Boolean {
        while (true) {
            val current = _uiState.value
            if (!current.isRecreateRequired) return false
            if (_uiState.compareAndSet(current, current.copy(isRecreateRequired = false))) return true
        }
    }

    fun showPrivacyNotice() = showNotice(LegalDocument.PRIVACY)

    fun showTermsNotice() = showNotice(LegalDocument.TERMS)

    fun dismissNotice() {
        _uiState.update { it.copy(activeDialog = null) }
    }

    fun requestSignOut() {
        retry()
        if (_uiState.value.isSigningOut) return
        val uid = authRepository.getCurrentUserId() ?: return
        savedStateHandle[SIGN_OUT_USER_ID] = uid
        val pendingCount = if (pendingCompletionUserId == uid) latestPendingCompletionCount else null
        savedStateHandle[SIGN_OUT_PENDING_COUNT] = pendingCount
        savedStateHandle[SIGN_OUT_PREVIOUS_PENDING_COUNT] = null
        savedStateHandle[LANGUAGE_SELECTION] = false
        savedStateHandle[SIGN_OUT_CONFIRMATION] = true
        _uiState.update {
            it.copy(
                activeDialog = SettingsDialog.SignOutConfirmation,
                isSignOutFailed = false,
                pendingCompletionCount = pendingCount,
                previousPendingCompletionCount = null
            )
        }
    }

    fun cancelSignOut() {
        if (_uiState.value.isSigningOut) return
        savedStateHandle[SIGN_OUT_CONFIRMATION] = false
        savedStateHandle[SIGN_OUT_PREVIOUS_PENDING_COUNT] = null
        _uiState.update { it.copy(activeDialog = null, previousPendingCompletionCount = null) }
    }

    fun confirmSignOut() {
        if (!_uiState.value.isSignOutConfirmationVisible || _uiState.value.isSigningOut) return
        val uid = authRepository.getCurrentUserId()
        if (uid == null || uid != savedStateHandle.get<String>(SIGN_OUT_USER_ID)) {
            cancelSignOut()
            return
        }
        val confirmedCount = _uiState.value.pendingCompletionCount
        val pendingCount = if (pendingCompletionUserId == uid) latestPendingCompletionCount else null
        if (confirmedCount != null && (pendingCount == null || pendingCount > confirmedCount)) {
            val previousCount = if (pendingCount != null && pendingCount > confirmedCount) confirmedCount else null
            savedStateHandle[SIGN_OUT_PREVIOUS_PENDING_COUNT] = previousCount
            savedStateHandle[SIGN_OUT_PENDING_COUNT] = pendingCount
            _uiState.update {
                it.copy(
                    pendingCompletionCount = pendingCount,
                    previousPendingCompletionCount = previousCount
                )
            }
            return
        }
        lastConfirmedPendingCount = confirmedCount
        savedStateHandle[SIGN_OUT_CONFIRMATION] = false
        savedStateHandle[SIGN_OUT_PREVIOUS_PENDING_COUNT] = null
        executeSignOut(uid)
    }

    fun retrySignOut() {
        if (!_uiState.value.isSignOutFailed || _uiState.value.isSigningOut) return
        val uid = authRepository.getCurrentUserId()
        if (uid == null) {
            _uiState.value = SettingsUiState()
            return
        }
        val confirmedCount = lastConfirmedPendingCount
        val pendingCount = if (pendingCompletionUserId == uid) latestPendingCompletionCount else null
        if (confirmedCount != null && (pendingCount == null || pendingCount > confirmedCount)) {
            val previousCount = if (pendingCount != null && pendingCount > confirmedCount) confirmedCount else null
            savedStateHandle[SIGN_OUT_USER_ID] = uid
            savedStateHandle[SIGN_OUT_PENDING_COUNT] = pendingCount
            savedStateHandle[SIGN_OUT_PREVIOUS_PENDING_COUNT] = previousCount
            savedStateHandle[LANGUAGE_SELECTION] = false
            savedStateHandle[SIGN_OUT_CONFIRMATION] = true
            _uiState.update {
                it.copy(
                    activeDialog = SettingsDialog.SignOutConfirmation,
                    isSignOutFailed = false,
                    pendingCompletionCount = pendingCount,
                    previousPendingCompletionCount = previousCount
                )
            }
            return
        }
        executeSignOut(uid)
    }

    private fun executeSignOut(uid: String) {
        _uiState.update {
            it.copy(
                activeDialog = null,
                isSigningOut = true,
                isSignOutFailed = false,
                previousPendingCompletionCount = null
            )
        }
        viewModelScope.launch {
            try {
                if (authRepository.getCurrentUserId() != uid) {
                    resetSignOutState()
                    return@launch
                }
                val result = authRepository.signOut()
                val currentUid = authRepository.getCurrentUserId()
                if (currentUid == null || currentUid == uid) {
                    _uiState.update { it.copy(isSigningOut = false, isSignOutFailed = result.isFailure) }
                } else resetSignOutState()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (authRepository.getCurrentUserId() == uid)
                    _uiState.update { it.copy(isSigningOut = false, isSignOutFailed = true) }
                else resetSignOutState()
            }
        }
    }

    private fun resetSignOutState() {
        _uiState.update {
            it.copy(
                activeDialog = null,
                isSigningOut = false,
                isSignOutFailed = false,
                pendingCompletionCount = null
            )
        }
    }

    private fun showNotice(notice: LegalDocument) {
        if (_uiState.value.isSigningOut) return
        savedStateHandle[LANGUAGE_SELECTION] = false
        savedStateHandle[SIGN_OUT_CONFIRMATION] = false
        savedStateHandle[SIGN_OUT_PREVIOUS_PENDING_COUNT] = null
        _uiState.update {
            it.copy(
                activeDialog = SettingsDialog.Notice(notice),
                previousPendingCompletionCount = null
            )
        }
    }
}

package com.project.speakmate.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.User
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.SavedVocabularyRepository
import com.project.speakmate.domain.repository.UserRepository
import com.project.speakmate.domain.rules.SavedVocabularyRules
import com.project.speakmate.ui.components.assessment.AssessmentCriteriaUiMapper
import com.project.speakmate.ui.profile.state.ProfileUiState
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
class ProfileViewModel
@Inject
constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val savedVocabularyRepository: SavedVocabularyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private var observedUserId: String? = null
    private var profileObservationJob: Job? = null
    private var vocabularyObservationJob: Job? = null

    init {
        observeCurrentUser()
    }

    fun observeCurrentUser() {
        profileObservationJob?.cancel()
        profileObservationJob =
            viewModelScope.launch {
                try {
                    authRepository.observeSignedInUserId().distinctUntilChanged().collectLatest { uid ->
                        if (uid != observedUserId) {
                            observedUserId = uid
                            vocabularyObservationJob?.cancel()
                            vocabularyObservationJob = null
                            _uiState.value = ProfileUiState(isLoading = uid != null)
                        }
                        _uiState.update { it.copy(isLoading = uid != null, isProfileLoadFailed = false) }
                        if (uid != null) {
                            if (vocabularyObservationJob?.isActive != true ||
                                _uiState.value.isSavedVocabularyCountFailed) {
                                startVocabularyObservation(uid)
                            }
                            try {
                                userRepository.observeUser(uid).collect { user ->
                                    if (currentUserIdOrNull() == uid && observedUserId == uid) {
                                        if (user != null && user.userId == uid) {
                                            _uiState.update { current ->
                                                toUiState(
                                                    user = user,
                                                    savedVocabularyCount = current.savedVocabularyCount,
                                                    isSavedVocabularyCountFailed = current.isSavedVocabularyCountFailed
                                                )
                                            }
                                        } else {
                                            _uiState.update {
                                                it.copy(isLoading = false, isProfileLoadFailed = true)
                                            }
                                        }
                                    }
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                showProfileLoadFailure()
                            }
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    showProfileLoadFailure()
                }
            }
    }

    fun retryProfile() = observeCurrentUser()

    fun retryVocabularyCount() {
        val uid = observedUserId ?: currentUserIdOrNull() ?: return
        _uiState.update { it.copy(savedVocabularyCount = null, isSavedVocabularyCountFailed = false) }
        startVocabularyObservation(uid)
    }

    private fun startVocabularyObservation(uid: String) {
        vocabularyObservationJob?.cancel()
        _uiState.update { it.copy(isSavedVocabularyCountFailed = false) }
        vocabularyObservationJob =
            viewModelScope.launch {
                try {
                    savedVocabularyRepository.observeSavedVocabularies().collect { vocabulary ->
                        if (currentUserIdOrNull() == uid && observedUserId == uid) {
                            _uiState.update {
                                it.copy(
                                    savedVocabularyCount =
                                        vocabulary.distinctBy(SavedVocabularyRules::getIdentity).size,
                                    isSavedVocabularyCountFailed = false
                                )
                            }
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    if (currentUserIdOrNull() == uid && observedUserId == uid) {
                        _uiState.update {
                            it.copy(savedVocabularyCount = null, isSavedVocabularyCountFailed = true)
                        }
                    }
                }
            }
    }

    private fun showProfileLoadFailure() {
        val uid = currentUserIdOrNull()
        if (uid != null && uid == observedUserId) {
            _uiState.update { it.copy(isLoading = false, isProfileLoadFailed = true) }
        } else {
            observedUserId = null
            vocabularyObservationJob?.cancel()
            vocabularyObservationJob = null
            _uiState.value = ProfileUiState(isLoading = false, isProfileLoadFailed = true)
        }
    }

    private fun currentUserIdOrNull(): String? =
        try {
            authRepository.requireCurrentUserId()
        } catch (_: IllegalStateException) {
            null
        }

    private fun toUiState(
        user: User,
        savedVocabularyCount: Int?,
        isSavedVocabularyCountFailed: Boolean
    ): ProfileUiState {
        val criteria = user.latestAssessmentCriteria
        val isAssessed = user.level != SpeakingLevel.NOT_ASSESSED
        val promotedAtMillis =
            user.lastPromotedAt?.time?.takeIf { isAssessed && user.level != SpeakingLevel.A1 }
        return ProfileUiState(
            displayName = user.displayName,
            email = user.email,
            avatarUrl = user.photoUrl,
            level = user.level,
            isLoading = false,
            hasLoaded = true,
            lastAssessedAtMillis = user.lastAssessedAt?.time.takeIf { isAssessed },
            lastPromotedAtMillis = promotedAtMillis,
            savedVocabularyCount = savedVocabularyCount,
            isSavedVocabularyCountFailed = isSavedVocabularyCountFailed,
            skills = AssessmentCriteriaUiMapper.toCriteria(criteria.takeIf { isAssessed })
        )
    }
}

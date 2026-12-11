package com.project.speakmate.ui.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.project.speakmate.app.AppRoute
import com.project.speakmate.domain.model.FreePractice
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.ScenarioPreparationMetadata
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.PracticeRepository
import com.project.speakmate.domain.repository.ScenarioRepository
import com.project.speakmate.ui.practice.state.ScenarioPreparationLoadError
import com.project.speakmate.ui.practice.state.ScenarioPreparationPresentation
import com.project.speakmate.ui.practice.state.ScenarioPreparationUiState
import com.project.speakmate.utils.extension.defaultEmpty
import com.project.speakmate.utils.extension.defaultFalse
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ScenarioPreparationViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val practiceRepository: PracticeRepository,
    private val scenarioRepository: ScenarioRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private data class ValidatedScenarioDetails(
        val practice: FreePractice,
        val scenario: Scenario,
        val metadata: ScenarioPreparationMetadata
    )

    private val route = try { savedStateHandle.toRoute<AppRoute.ScenarioPreparation>() } catch (_: IllegalArgumentException) { null }
    private val practiceId = route?.practiceId.defaultEmpty()
    private val shouldRequireServer = route?.isCalling.defaultFalse()
    private val _uiState = MutableStateFlow(ScenarioPreparationUiState())
    val uiState: StateFlow<ScenarioPreparationUiState> = _uiState.asStateFlow()
    private var preparationJob: Job? = null
    private var verificationJob: Job? = null
    private var preparedUserId: String? = null

    init { loadScenarioDetails() }

    fun loadScenarioDetails() {
        preparedUserId = null
        cancelStart()
        preparationJob?.cancel()
        if (practiceId.isBlank()) {
            publishRemoved()
            return
        }
        val requireServer = shouldRequireServer || _uiState.value.hasRefreshError
        preparationJob = viewModelScope.launch {
            _uiState.update {
                if (it.scenario != null) {
                    it.copy(
                        isReloading = true,
                        hasRefreshError = false,
                        loadError = null
                    )
                } else {
                    ScenarioPreparationUiState()
                }
            }
            try {
                val uid = authRepository.requireCurrentUserId()
                val details = fetchValidatedDetails(uid = uid, requireServer = requireServer)
                ensureActive()
                check(authRepository.requireCurrentUserId() == uid)
                preparedUserId = uid
                publishSuccess(details = details, isStarting = false, isStartReady = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (failure is NoSuchElementException) {
                    publishRemoved()
                } else {
                    showError()
                }
            }
        }
    }

    fun prepareCall() {
        val state = _uiState.value
        val scenario = state.scenario ?: return
        val uid = authRepository.getCurrentUserId() ?: return
        if (uid != preparedUserId ||
            state.isStarting ||
            state.isReloading ||
            state.isStartReady ||
            state.hasRefreshError ||
            verificationJob?.isActive == true ||
            state.presentation != ScenarioPreparationPresentation.SUCCESS ||
            scenario.scenarioId != state.scenarioId ||
            scenario.scenarioId.isBlank() ||
            scenario.name.isBlank() ||
            scenario.promptTemplate.isBlank()) return

        _uiState.update { it.copy(isStarting = true, isStartReady = false, loadError = null) }
        verificationJob = viewModelScope.launch {
            try {
                val details = fetchValidatedDetails(uid = uid, requireServer = true)
                ensureActive()
                check(authRepository.requireCurrentUserId() == uid)
                preparedUserId = uid
                publishSuccess(details = details, isStarting = true, isStartReady = true)
            } catch (cancelled: CancellationException) {
                _uiState.update { it.copy(isStarting = false, isStartReady = false) }
                throw cancelled
            } catch (failure: Exception) {
                if (failure is NoSuchElementException) {
                    publishRemoved()
                } else {
                    showError()
                }
            }
        }
    }

    fun consumeStartReady(): Boolean {
        val state = _uiState.value
        val uid = authRepository.getCurrentUserId() ?: return false
        return uid == preparedUserId && state.isStartReady && _uiState.compareAndSet(state, state.copy(isStartReady = false))
    }

    fun cancelStart() {
        verificationJob?.cancel()
        verificationJob = null
        _uiState.update { it.copy(isStarting = false, isStartReady = false) }
    }

    private suspend fun fetchValidatedDetails(uid: String, requireServer: Boolean): ValidatedScenarioDetails {
        check(authRepository.requireCurrentUserId() == uid)
        val practice = practiceRepository.getScenarioCatalog(requireServer = requireServer).getOrThrow()
            .firstOrNull { it.practiceId == practiceId }
            ?: throw NoSuchElementException()
        val scenario =
            checkNotNull(scenarioRepository.getScenario(practice.scenarioId, requireServer = requireServer)) {
                "Scenario '${practice.scenarioId}' is missing or invalid."
            }
        check(scenario.scenarioId == practice.scenarioId && scenario.name.isNotBlank() && scenario.promptTemplate.isNotBlank())
        val metadata = practiceRepository.getScenarioPreparationMetadata(scenario.scenarioId, requireServer = requireServer).getOrThrow()
        check(metadata.aiRole.isNotBlank())
        return ValidatedScenarioDetails(practice = practice, scenario = scenario, metadata = metadata)
    }

    private fun publishSuccess(
        details: ValidatedScenarioDetails,
        isStarting: Boolean,
        isStartReady: Boolean
    ) {
        _uiState.update {
            it.copy(
                presentation = ScenarioPreparationPresentation.SUCCESS,
                loadError = null,
                scenarioId = details.scenario.scenarioId,
                category = details.practice.category,
                title = details.scenario.name,
                imageUrl = details.metadata.imageUrl,
                context = details.metadata.uiContext.ifBlank { details.scenario.description },
                aiRole = details.metadata.aiRole,
                preCallHint = details.metadata.preCallHint,
                scenario = details.scenario,
                isStarting = isStarting,
                isReloading = false,
                hasRefreshError = false,
                isStartReady = isStartReady,
                suggestedLevel = details.metadata.suggestedLevel,
                estimatedDurationMinutes = details.metadata.estimatedDurationMinutes
            )
        }
    }

    private fun publishRemoved() {
        preparedUserId = null
        _uiState.update {
            it.copy(
                presentation = ScenarioPreparationPresentation.REMOVED,
                loadError = ScenarioPreparationLoadError.REMOVED,
                scenario = null,
                isStarting = false,
                isReloading = false,
                hasRefreshError = false,
                isStartReady = false
            )
        }
    }

    private fun showError() {
        _uiState.update {
            it.copy(
                presentation =
                    if (it.scenario == null) ScenarioPreparationPresentation.ERROR
                    else ScenarioPreparationPresentation.SUCCESS,
                loadError = ScenarioPreparationLoadError.UNAVAILABLE,
                hasRefreshError = it.scenario != null,
                isStarting = false,
                isReloading = false,
                isStartReady = false
            )
        }
    }
}

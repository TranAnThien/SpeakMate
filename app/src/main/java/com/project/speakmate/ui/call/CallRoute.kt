package com.project.speakmate.ui.call

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.CallSessionState
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.ui.call.components.CallAudioVisualizer
import com.project.speakmate.ui.call.components.CallDurationLabel
import com.project.speakmate.ui.call.state.CallPresentation
import com.project.speakmate.utils.extension.default
import kotlinx.coroutines.flow.StateFlow

@Composable
fun CallRoute(
    scenario: Scenario,
    activityType: CallActivityType,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    communicativeGoal: String = "",
    onCallFinished: ((CallSessionState) -> Unit)? = null,
    activityContext: CallActivityContext? = null,
    onPracticeCompleted: ((String) -> Unit)? = null,
    shouldSavePractice: Boolean = true
) {
    val assessmentContext = activityContext as? CallActivityContext.Assessment
    val trainingContext = activityContext as? CallActivityContext.Training
    val viewModel: CallViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onExitRequested by rememberUpdatedState(onExit)
    val onFinished by rememberUpdatedState(onCallFinished)
    val onCompleted by rememberUpdatedState(onPracticeCompleted)
    val lifecycleOwner = LocalLifecycleOwner.current
    val finishedSession = state.finishedSession
    val permissionController =
        rememberCallPermissionController(
            viewModel = viewModel,
            scenario = scenario,
            activityType = activityType,
            communicativeGoal = communicativeGoal,
            activityContext = activityContext,
            shouldSavePractice = shouldSavePractice
        )
    LaunchedEffect(viewModel, lifecycleOwner, scenario.scenarioId, activityType) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (viewModel.consumeStartReady()) permissionController.onRequestStart()
        }
    }
    if (state.isExitReady) {
        LaunchedEffect(viewModel, lifecycleOwner) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (viewModel.consumeExit()) onExitRequested()
            }
        }
    }
    if (finishedSession != null && !state.isExiting) {
        LaunchedEffect(finishedSession, lifecycleOwner) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (viewModel.consumeFinishedSession(
                    hasCallResultConsumer = onFinished != null,
                    hasPracticeResultConsumer = onCompleted != null
                )) {
                    if (onFinished != null) onFinished?.invoke(finishedSession) else onExitRequested()
                }
            }
        }
    }
    val completionAttemptId = state.completionAttemptId
    if (onPracticeCompleted != null && completionAttemptId != null && !state.isExiting) {
        LaunchedEffect(completionAttemptId, lifecycleOwner) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (viewModel.handoffCompletion()) onCompleted?.invoke(completionAttemptId)
            }
        }
    }
    BackHandler {
        when {
            state.microphonePermission != null -> permissionController.onDismissPermission()
            state.isTitleVisible -> viewModel.hideTitle()
            state.isEndConfirmationVisible -> viewModel.dismissEndConfirmation()
            state.dictionary != null -> viewModel.closeDictionary()
            state.isTranscriptVisible -> viewModel.closeTranscript()
            state.presentation == CallPresentation.READY || state.presentation == CallPresentation.FAILED ->
                viewModel.exitCall()
            else -> viewModel.requestEndCall()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val microphonePermission = state.microphonePermission
        if (microphonePermission != null) {
            MicrophonePermissionScreen(
                state = microphonePermission,
                onRequestPermission = permissionController.onRequestPermission,
                onOpenSettings = permissionController.onOpenSettings,
                onRecheckPermission = permissionController.onRecheckPermission,
                onBack = permissionController.onDismissPermission,
                modifier = modifier,
                title = scenario.name
            )
        } else {
            val shouldShowDuration =
                state.presentation != CallPresentation.READY && state.presentation != CallPresentation.CONNECTING
            val isAudioMeterActive =
                !state.isMuted &&
                    state.presentation != CallPresentation.READY &&
                    state.presentation != CallPresentation.CONNECTING &&
                    state.presentation != CallPresentation.PAUSED &&
                    state.presentation != CallPresentation.RECONNECTING &&
                    state.presentation != CallPresentation.FINALIZING &&
                    state.presentation != CallPresentation.MICROPHONE_BLOCKED &&
                    state.presentation != CallPresentation.PROCESSING
            CallScreen(
                state = state,
                title = scenario.name,
                activityIndex = assessmentContext?.step.default(state.activityIndex),
                activityLevel = assessmentContext?.targetLevel,
                activityRole = assessmentContext?.role,
                goalNumber = trainingContext?.goalNumber ?: state.goalNumber,
                goalTitle = trainingContext?.goalTitle?.ifBlank { state.goalTitle } ?: state.goalTitle,
                isReplay = trainingContext?.isReplay ?: state.isReplay,
                onReturnToPreparation = viewModel::exitCall,
                onToggleMute = viewModel::toggleMute,
                onEndCall = viewModel::requestEndCall,
                onConfirmEndCall = viewModel::confirmEndCall,
                onContinueCall = viewModel::dismissEndConfirmation,
                onRetry =
                    if (state.hasCompletionError) viewModel::retryCompletion else permissionController.onRequestStart,
                onExit = viewModel::exitCall,
                onOpenTranscript = viewModel::openTranscript,
                onCloseTranscript = viewModel::closeTranscript,
                onSelectTranscriptWord = viewModel::selectWord,
                onShowTranscriptWordHint = viewModel::showTranscriptWordHint,
                onCloseDictionary = viewModel::closeDictionary,
                onPlayDictionaryWord = viewModel::playDictionaryWord,
                onSaveDictionaryWord = viewModel::saveDictionaryWord,
                modifier = modifier,
                onResumeCall = viewModel::resumeCall,
                onRetryDictionary = viewModel::retryLookup,
                durationContent = {
                    if (shouldShowDuration) {
                        CallLiveDuration(viewModel.durationLabel)
                    }
                },
                audioMeter = { meterModifier ->
                    CallLiveAudioMeter(
                        level = viewModel.audioLevel,
                        isActive = isAudioMeterActive,
                        modifier = meterModifier
                    )
                },
                onShowTitle = viewModel::showTitle,
                onHideTitle = viewModel::hideTitle,
                onStopDictionaryWord = viewModel::stopDictionaryWord,
                onOpenMicrophoneSettings = permissionController.onOpenSettings
            )
        }
        CallPermissionNoticeRoute(
            isNoticeReady = state.isSettingsUnavailableNoticeReady,
            viewModel = viewModel,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun CallLiveDuration(duration: StateFlow<String>) {
    val label by duration.collectAsStateWithLifecycle()
    CallDurationLabel(label)
}

@Composable
private fun CallLiveAudioMeter(level: StateFlow<Float>, isActive: Boolean, modifier: Modifier) {
    val audioLevel = level.collectAsStateWithLifecycle()
    val readLevel = remember(audioLevel) { { audioLevel.value } }
    CallAudioVisualizer(readLevel = readLevel, modifier = modifier, isActive = isActive)
}

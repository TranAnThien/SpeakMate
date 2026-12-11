package com.project.speakmate.ui.placement

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.placement.components.PlacementDialogs
import com.project.speakmate.ui.placement.components.PlacementGradingFailureContent
import com.project.speakmate.ui.placement.components.PlacementExpiredContent
import com.project.speakmate.ui.placement.components.PlacementTaskStatusContent
import com.project.speakmate.ui.placement.state.PlacementPhase
import com.project.speakmate.ui.placement.state.PlacementStatus
import com.project.speakmate.ui.placement.state.PlacementStatusUiState
import com.project.speakmate.ui.placement.state.PlacementUiState
import com.project.speakmate.utils.extension.default

@Composable
fun PlacementScreen(
    state: PlacementUiState,
    isCallDestination: Boolean,
    onExit: () -> Unit,
    onContinueAssessment: () -> Unit,
    onRetry: () -> Unit,
    onRetryLoad: () -> Unit,
    onRetryGrading: () -> Unit,
    onRestartExpired: () -> Unit,
    onStart: () -> Unit,
    onSkip: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onDiscardCheckpoint: () -> Unit,
    onRetryRemoveCheckpoint: () -> Unit,
    onDismissDialog: () -> Unit,
    onDiscardRecording: () -> Unit,
    onConfirmResultSaved: () -> Unit,
    modifier: Modifier = Modifier,
    callContent: @Composable () -> Unit = {}
) {
    PlacementDialogs(
        activeDialog = state.activeDialog,
        isRemovingCheckpoint = state.isRemovingCheckpoint,
        onResume = onResume,
        onRestart = onRestart,
        onDiscardCheckpoint = onDiscardCheckpoint,
        onRetryRemoveCheckpoint = onRetryRemoveCheckpoint,
        onDismiss = onDismissDialog,
        onDiscardRecording = onDiscardRecording
    )
    val shouldShowCall = state.phase == PlacementPhase.CALLING
    if (shouldShowCall != isCallDestination ||
        state.phase == PlacementPhase.ALREADY_ASSESSED ||
        state.phase == PlacementPhase.LOADING) {
        PlacementTaskStatusContent(
            state = PlacementStatusUiState(status = PlacementStatus.LOADING),
            onExit = onExit,
            onContinueAssessment = onContinueAssessment,
            onRetryAssessment = onRetry,
            modifier = modifier
        )
        return
    }

    if (state.pendingGradingReason != null) {
        PlacementGradingFailureContent(
            onBack = onExit,
            onRetryGrading = onRetryGrading,
            modifier = modifier
        )
        return
    }
    if (state.recoveryProblem != null) {
        PlacementExpiredContent(
            onStartAgain = onRestartExpired,
            onBack = onExit,
            modifier = modifier
        )
        return
    }
    when {
        state.phase == PlacementPhase.INTRODUCTION ->
            PlacementIntroductionScreen(
                onBack = onExit,
                onStartAssessment = onStart,
                onSkipAssessment = onSkip,
                modifier = modifier,
                hasSaveFailed = state.saveFailed,
                isSaving = state.isSavingResult,
                isStarting = state.isStartingAssessment
            )
        state.phase == PlacementPhase.RESUME_PROMPT ->
            Box(modifier) {
                PlacementIntroductionScreen(
                    onBack = onExit,
                    onStartAssessment = onStart,
                    onSkipAssessment = onSkip,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
        state.phase == PlacementPhase.CALLING -> callContent()
        state.phase == PlacementPhase.NEXT_TASK ->
            PlacementTaskStatusContent(
                state =
                    PlacementStatusUiState(
                        status = PlacementStatus.CONFIRMATION,
                        isTimeLimitReached = state.hasReachedAudioLimit,
                        nextTask = state.nextTask,
                        taskNumber = state.currentTaskNumber,
                        taskRole = state.taskRole,
                        assessmentLevel = state.currentTask?.targetLevel.default(SpeakingLevel.NOT_ASSESSED)
                    ),
                onExit = onExit,
                onContinueAssessment = onContinueAssessment,
                onRetryAssessment = onRetry,
                modifier = modifier
            )
        state.phase == PlacementPhase.GRADING ||
            state.phase == PlacementPhase.INSUFFICIENT_EVIDENCE ||
            state.phase == PlacementPhase.UNDETERMINED -> {
            val status =
                when (state.phase) {
                    PlacementPhase.GRADING -> PlacementStatus.PROCESSING
                    PlacementPhase.INSUFFICIENT_EVIDENCE -> PlacementStatus.INSUFFICIENT_EVIDENCE
                    else -> PlacementStatus.UNDETERMINED
                }
            PlacementTaskStatusContent(
                state =
                    PlacementStatusUiState(
                        status = status,
                        taskNumber = state.currentTaskNumber,
                        taskRole = state.taskRole,
                        assessmentLevel = state.currentTask?.targetLevel.default(SpeakingLevel.NOT_ASSESSED),
                        isTimeLimitReached = state.hasReachedAudioLimit,
                        insufficientReason = state.insufficientReason,
                        stopReason = state.stopReason,
                        canRetryLoad = state.canRetryLoad
                    ),
                onExit = onExit,
                onContinueAssessment = onContinueAssessment,
                onRetryAssessment = when {
                    state.canRetryLoad -> onRetryLoad
                    state.phase == PlacementPhase.UNDETERMINED -> onRestartExpired
                    else -> onRetry
                },
                modifier = modifier
            )
        }
        state.phase == PlacementPhase.RESULT -> {
            val result = state.result
            if (result != null)
                PlacementResultScreen(
                    state =
                        PlacementUiMapper.toResult(
                            result = result,
                            isSavingResult = state.isSavingResult,
                            saveFailed = state.saveFailed,
                            isResultSaved = state.isResultSaved
                        ),
                    onBack = onExit,
                    onStartTrainingPath = onConfirmResultSaved,
                    modifier = modifier
                )
        }
    }
}

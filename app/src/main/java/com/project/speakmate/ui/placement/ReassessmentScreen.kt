package com.project.speakmate.ui.placement

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.project.speakmate.ui.placement.components.PlacementExpiredContent
import com.project.speakmate.ui.placement.components.ReassessmentDialogs
import com.project.speakmate.ui.placement.components.ReassessmentStatusScreen
import com.project.speakmate.ui.placement.state.PromotionIntroductionUiState
import com.project.speakmate.ui.placement.state.ReassessmentPhase
import com.project.speakmate.ui.placement.state.ReassessmentUiState
import com.project.speakmate.utils.extension.default

@Composable
fun ReassessmentScreen(
    state: ReassessmentUiState,
    isCallDestination: Boolean,
    onExit: () -> Unit,
    onContinueAssessment: () -> Unit,
    onRetryTask: () -> Unit,
    onRetryLoad: () -> Unit,
    onRetryGrading: () -> Unit,
    onStart: () -> Unit,
    onRetrySave: () -> Unit,
    onOpenProfile: () -> Unit,
    onDismissDialog: () -> Unit,
    onDiscardAssessment: () -> Unit,
    modifier: Modifier = Modifier,
    callContent: @Composable () -> Unit = {}
) {
    ReassessmentDialogs(
        activeDialog = state.activeDialog,
        onDismiss = onDismissDialog,
        onDiscard = onDiscardAssessment
    )
    val shouldShowCall = state.phase == ReassessmentPhase.CALLING
    if (shouldShowCall != isCallDestination ||
        state.phase == ReassessmentPhase.LOADING ||
        state.phase == ReassessmentPhase.CLOSED) {
        ReassessmentStatusScreen(
            phase = ReassessmentPhase.LOADING,
            step = null,
            targetLevel = state.nextLevel,
            hasPendingGrading = false,
            hasReachedAudioLimit = false,
            onExit = onExit,
            onContinue = onContinueAssessment,
            onRetryLoad = onRetryLoad,
            onRetryGrading = onRetryGrading,
            modifier = modifier
        )
        return
    }
    if (state.recoveryProblem != null) {
        PlacementExpiredContent(
            onStartAgain = onRetryLoad,
            onBack = onExit,
            modifier = modifier
        )
        return
    }
    if (state.pendingGradingReason != null) {
        ReassessmentStatusScreen(
            phase = state.phase,
            step = state.assessment?.step,
            targetLevel = state.nextLevel,
            hasPendingGrading = true,
            hasReachedAudioLimit = state.hasReachedAudioLimit,
            onExit = onExit,
            onContinue = onContinueAssessment,
            onRetryLoad = onRetryLoad,
            onRetryGrading = onRetryGrading,
            modifier = modifier
        )
        return
    }
    when (state.phase) {
        ReassessmentPhase.INTRODUCTION ->
            PromotionIntroductionScreen(
                state = PromotionIntroductionUiState(currentLevel = state.currentLevel, nextLevel = state.nextLevel),
                onBack = onExit,
                onStartAssessment = onStart,
                onReturnToPath = onExit,
                modifier = modifier
            )
        ReassessmentPhase.CALLING -> callContent()
        ReassessmentPhase.GRADING,
        ReassessmentPhase.NEXT_TASK,
        ReassessmentPhase.ERROR ->
            ReassessmentStatusScreen(
                phase = state.phase,
                step = state.assessment?.step,
                targetLevel = state.assessment?.currentTask?.targetLevel.default(state.nextLevel),
                hasPendingGrading = false,
                hasReachedAudioLimit = state.hasReachedAudioLimit,
                onExit = onExit,
                onContinue = onContinueAssessment,
                onRetryLoad = onRetryLoad,
                onRetryGrading = onRetryGrading,
                modifier = modifier
            )
        ReassessmentPhase.RESULT ->
            ReassessmentCompletedResult(
                state = state,
                onRetry = onRetryTask,
                onRetrySave = onRetrySave,
                onReturnToPath = onExit,
                onOpenProfile = onOpenProfile,
                modifier = modifier
            )
        ReassessmentPhase.LOADING,
        ReassessmentPhase.CLOSED -> Unit
    }
}

@Composable
private fun ReassessmentCompletedResult(
    state: ReassessmentUiState,
    onRetry: () -> Unit,
    onRetrySave: () -> Unit,
    onReturnToPath: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier
) {
    PromotionResultScreen(
        state = ReassessmentUiMapper.toResult(state),
        onBack = onReturnToPath,
        onOpenPromotedPath = onReturnToPath,
        onReturnToCurrentPath = onReturnToPath,
        onRetryAssessment = onRetry,
        modifier = modifier,
        onRetrySave = onRetrySave,
        onOpenProfile = onOpenProfile
    )
}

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
    val isLoadingStatus =
        shouldShowCall != isCallDestination ||
            state.phase == ReassessmentPhase.LOADING ||
            state.phase == ReassessmentPhase.CLOSED
    if (!isLoadingStatus && state.recoveryProblem != null) {
        PlacementExpiredContent(
            onStartAgain = onRetryLoad,
            onBack = onExit,
            modifier = modifier
        )
        return
    }
    val isPendingGrading = !isLoadingStatus && state.pendingGradingReason != null
    val isPhaseStatus =
        !isLoadingStatus &&
            !isPendingGrading &&
            (state.phase == ReassessmentPhase.GRADING ||
                state.phase == ReassessmentPhase.NEXT_TASK ||
                state.phase == ReassessmentPhase.ERROR)
    if (isLoadingStatus || isPendingGrading || isPhaseStatus) {
        ReassessmentStatusScreen(
            phase = if (isLoadingStatus) ReassessmentPhase.LOADING else state.phase,
            step = if (isLoadingStatus) null else state.assessment?.step,
            targetLevel =
                if (isPhaseStatus) state.assessment?.currentTask?.targetLevel.default(state.nextLevel)
                else state.nextLevel,
            hasPendingGrading = isPendingGrading,
            hasReachedAudioLimit = !isLoadingStatus && state.hasReachedAudioLimit,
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
        ReassessmentPhase.RESULT ->
            PromotionResultScreen(
                state = ReassessmentUiMapper.toResult(state),
                onExit = onExit,
                onRetryAssessment = onRetryTask,
                modifier = modifier,
                onRetrySave = onRetrySave,
                onOpenProfile = onOpenProfile
            )
        else -> Unit
    }
}

package com.project.speakmate.ui.placement

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.ui.placement.components.PlacementExpiredContent
import com.project.speakmate.ui.placement.components.PlacementGradingFailureContent
import com.project.speakmate.ui.placement.components.ReassessmentDialogs
import com.project.speakmate.ui.placement.components.ReassessmentStatusContent
import com.project.speakmate.ui.placement.state.PromotionIntroductionUiState
import com.project.speakmate.ui.placement.state.PromotionResultUiState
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
        ReassessmentStatusContent(
            phase = ReassessmentPhase.LOADING,
            step = null,
            targetLevel = state.nextLevel,
            hasReachedAudioLimit = false,
            onExit = onExit,
            onContinue = onContinueAssessment,
            onRetryLoad = onRetryLoad,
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
        PlacementGradingFailureContent(
            headerTitle = stringResource(R.string.promotion_header),
            title = stringResource(R.string.promotion_grading_failed_title),
            description = stringResource(R.string.promotion_grading_failed_description),
            onBack = onExit,
            onRetryGrading = onRetryGrading,
            modifier = modifier,
            isTimeLimitReached = state.hasReachedAudioLimit
        )
        return
    }
    if (state.phase == ReassessmentPhase.GRADING ||
        state.phase == ReassessmentPhase.NEXT_TASK ||
        state.phase == ReassessmentPhase.ERROR) {
        ReassessmentStatusContent(
            phase = state.phase,
            step = state.assessment?.step,
            targetLevel = state.assessment?.currentTask?.targetLevel.default(state.nextLevel),
            hasReachedAudioLimit = state.hasReachedAudioLimit,
            onExit = onExit,
            onContinue = onContinueAssessment,
            onRetryLoad = onRetryLoad,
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
                state =
                    PromotionResultUiState(
                        transition = state.result,
                        currentLevel = state.currentLevel,
                        nextLevel = state.nextLevel,
                        isSaving = state.isSaving,
                        isSaveFailed = state.isSaveFailed,
                        isResultSaved = state.isSaved
                    ),
                onExit = onExit,
                onRetryAssessment = onRetryTask,
                modifier = modifier,
                onRetrySave = onRetrySave,
                onOpenProfile = onOpenProfile
            )
    }
}

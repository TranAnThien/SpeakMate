package com.project.speakmate.ui.training

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.card.HighlightTextCard
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.state.AssessmentPendingContent
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.components.GoalAssessmentOutcome
import com.project.speakmate.ui.training.components.GoalAssessmentResultDetails
import com.project.speakmate.ui.training.components.GoalAssessmentStatusContent
import com.project.speakmate.ui.training.state.GoalAssessmentPresentation
import com.project.speakmate.ui.training.state.GoalAssessmentResultUiState

@Composable
fun GoalAssessmentResultScreen(
    state: GoalAssessmentResultUiState,
    onBack: () -> Unit,
    onReviewLessons: () -> Unit,
    onRetryAssessment: () -> Unit,
    onOpenNextGoal: () -> Unit,
    onViewCompletedPath: () -> Unit,
    onReturnToPath: () -> Unit,
    onRetrySave: () -> Unit,
    onRetryProgress: () -> Unit,
    onRetryGrading: () -> Unit,
    onSaveUnassessed: () -> Unit,
    modifier: Modifier = Modifier,
    onViewSession: (() -> Unit)? = null
) {
    if (state.isAwaitingGrading) {
        AssessmentPendingContent(
            onBack = onBack,
            onRetryGrading = onRetryGrading,
            onSaveUnassessed = onSaveUnassessed,
            title = stringResource(R.string.goal_assessment_header),
            modifier = modifier
        )
        return
    }
    if (state.isUnavailable || state.hasLoadError && !state.isSaved) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(DesignColor.Background)
        ) {
            BackAppBar(
                title = stringResource(R.string.goal_assessment_result_header),
                onBack = onBack,
                isClose = true
            )
            GoalAssessmentStatusContent(
                title = stringResource(R.string.goal_assessment_unavailable_title),
                description = stringResource(R.string.goal_assessment_unavailable_description),
                modifier = Modifier.weight(1f)
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onViewSession != null) {
                    PrimaryButton(
                        text = stringResource(R.string.goal_assessment_view_session),
                        onClick = onViewSession
                    )
                } else if (state.hasLoadError) {
                    PrimaryButton(text = stringResource(R.string.content_retry), onClick = onRetryProgress)
                }
                SecondaryButton(
                    text = stringResource(R.string.goal_assessment_return_to_path),
                    onClick = onReturnToPath
                )
            }
        }
        return
    }
    val scrollState = rememberScrollState()
    val title = rememberGoalAssessmentResultTitle(state)
    val description = rememberGoalAssessmentResultDescription(state)
    val isProcessing = state.presentation == GoalAssessmentPresentation.PROCESSING
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
    ) {
        if (!isProcessing) {
            BackAppBar(
                title = stringResource(
                    when {
                        state.isSaving -> R.string.goal_assessment_saving_status
                        state.isReplay -> R.string.goal_assessment_replay_result_header
                        else -> R.string.goal_assessment_result_header
                    }
                ),
                onBack = onBack,
                isClose = true
            )
        }
        if (isProcessing) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                GoalAssessmentOutcome(presentation = state.presentation, title = title, description = description)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GoalAssessmentOutcome(presentation = state.presentation, title = title, description = description)
                val (feedbackTitle, feedbackText) = rememberGoalAssessmentResultFeedback(state)
                HighlightTextCard(
                    title = feedbackTitle,
                    text = feedbackText,
                    backgroundColor = DesignColor.SurfaceContainer
                )
                GoalAssessmentResultDetails(
                    actions = state.resultActions,
                    criteria = state.criteria,
                    isInsufficientEvidence = state.presentation == GoalAssessmentPresentation.INSUFFICIENT_EVIDENCE
                )
            }
            val isSaveBlocked = state.isSaveFailed && !state.canRetrySave
            val isPendingSave = !state.isSaved
            val returnsToPath = isSaveBlocked || state.presentation == GoalAssessmentPresentation.PASSED
            val (primaryText, onPrimaryAction, isPrimaryEnabled) =
                when {
                    isSaveBlocked -> Triple(R.string.goal_assessment_return_to_path, onReturnToPath, true)
                    state.isSaveFailed && state.isSaving ->
                        Triple(R.string.goal_assessment_confirming_save_action, onRetrySave, state.canContinue)
                    isPendingSave -> Triple(R.string.unit_result_retry_save, onRetrySave, state.canContinue)
                    state.isReadingProgress ->
                        Triple(R.string.goal_assessment_updating_progress, {}, false)
                    state.hasLoadError ->
                        Triple(
                            R.string.goal_assessment_reload_progress,
                            onRetryProgress,
                            state.isSaved
                        )
                    state.presentation == GoalAssessmentPresentation.NEXT_GOAL ->
                        Triple(R.string.goal_assessment_open_next_goal, onOpenNextGoal, state.canContinue)
                    state.presentation == GoalAssessmentPresentation.PATH_COMPLETED ->
                        Triple(R.string.goal_assessment_view_completed_path, onViewCompletedPath, state.canContinue)
                    returnsToPath -> Triple(R.string.goal_assessment_return_to_path, onReturnToPath, state.canContinue)
                    else -> Triple(R.string.goal_assessment_retry, onRetryAssessment, state.canContinue)
                }
            val shouldReturnToPath = !isSaveBlocked &&
                (isPendingSave || state.isReadingProgress || state.hasLoadError ||
                    state.presentation == GoalAssessmentPresentation.NEXT_GOAL ||
                    state.presentation == GoalAssessmentPresentation.INSUFFICIENT_EVIDENCE)
            val hasSavingBadge = state.isSaving && !state.isSaveFailed &&
                (state.isReplay || state.presentation != GoalAssessmentPresentation.PASSED)
            if (!hasSavingBadge) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PrimaryButton(
                        text = stringResource(primaryText),
                        onClick = onPrimaryAction,
                        enabled = isPrimaryEnabled,
                        isLoading = !isSaveBlocked && (state.isSaving || state.isReadingProgress)
                    )
                    SecondaryButton(
                        text = stringResource(
                            if (shouldReturnToPath) R.string.goal_assessment_return_to_path
                            else R.string.unit_result_review
                        ),
                        onClick = if (shouldReturnToPath) onReturnToPath else onReviewLessons
                    )
                }
            }
        }
    }
}

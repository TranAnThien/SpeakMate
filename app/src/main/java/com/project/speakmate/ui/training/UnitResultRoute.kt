package com.project.speakmate.ui.training

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.project.speakmate.R
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.ui.components.assessment.insufficientEvidenceDescriptionRes
import com.project.speakmate.ui.components.assessment.practiceSaveFailureText
import com.project.speakmate.ui.components.state.AssessmentPendingContent
import com.project.speakmate.ui.training.state.UnitResultPresentation

@Composable
fun UnitResultRoute(
    onBack: () -> Unit,
    onContinuePath: () -> Unit,
    onReplayUnit: () -> Unit,
    onRetryUnit: () -> Unit,
    onReviewLesson: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UnitResultViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.isAwaitingGrading) {
        AssessmentPendingContent(
            onBack = onBack,
            onRetryGrading = viewModel::retryGrading,
            onSaveUnassessed = viewModel::saveUnassessed,
            title = stringResource(R.string.unit_result_header),
            modifier = modifier
        )
        return
    }
    val explanation =
        if (state.presentation == UnitResultPresentation.PROCESSING && state.scenarioDescription.isNotBlank()) {
            state.scenarioDescription
        } else stringResource(
            when {
                state.isSaving -> R.string.assessment_result_saving
                state.isUnavailable -> R.string.unit_result_unavailable
                state.isReplay && state.presentation == UnitResultPresentation.PROCESSING ->
                    R.string.unit_result_replay_processing_explanation
                state.presentation == UnitResultPresentation.PROCESSING -> R.string.unit_result_processing_explanation
                state.presentation == UnitResultPresentation.INSUFFICIENT_EVIDENCE ->
                    insufficientEvidenceDescriptionRes(
                        reason = state.insufficientReason,
                        fallbackRes = R.string.unit_result_insufficient_explanation,
                        isSavedUnassessed = true
                    )
                state.presentation == UnitResultPresentation.FAIL_REQUIRED_ACTION ->
                    R.string.unit_result_runtime_required_action
                else -> R.string.unit_result_runtime_criteria
            },
            state.passedCriteriaCount
        )
    val heading =
        if (state.presentation == UnitResultPresentation.INSUFFICIENT_EVIDENCE) {
            stringResource(R.string.unit_result_insufficient_criteria_heading)
        } else
            stringResource(
                R.string.unit_result_speaking_criteria_heading,
                state.passedCriteriaCount
            )
    val fallbackFeedback =
        stringResource(
            when (state.presentation) {
                UnitResultPresentation.PASS ->
                    if (!state.isSaved) R.string.assessment_graded_pending_feedback
                    else R.string.unit_result_pass_feedback
                UnitResultPresentation.INSUFFICIENT_EVIDENCE -> R.string.unit_result_insufficient_feedback
                else -> R.string.unit_result_partial_feedback
            }
        )
    val saveFailed = practiceSaveFailureText(state.saveFailure)
    val resolvedFeedback =
        when {
            state.saveFailed && !state.isSaving -> when (state.saveFailure) {
                PracticeSaveFailure.NETWORK, PracticeSaveFailure.UNKNOWN, null ->
                    stringResource(
                        when {
                            state.isReplay && state.presentation == UnitResultPresentation.PASS ->
                                R.string.unit_result_replay_retry_save_description
                            state.isLastUnit && state.presentation == UnitResultPresentation.PASS ->
                                R.string.unit_result_goal_retry_save_description
                            else -> R.string.unit_result_retry_save_description
                        }
                    )
                else -> saveFailed
            }
            !state.isSaved && !state.isUnavailable && state.presentation != UnitResultPresentation.PROCESSING ->
                stringResource(
                    when {
                        state.isReplay && state.presentation == UnitResultPresentation.PASS ->
                            R.string.unit_result_replay_awaiting_save
                        state.isLastUnit && state.presentation == UnitResultPresentation.PASS ->
                            R.string.unit_result_goal_awaiting_save
                        else -> R.string.assessment_graded_pending_feedback
                    }
                )
            state.isReplay && state.isSaved && state.presentation == UnitResultPresentation.PASS ->
                if (state.currentGoalAssessmentTitle.isNotBlank()) {
                    stringResource(
                        R.string.unit_result_replay_current_goal_assessment,
                        state.currentGoalAssessmentTitle
                    )
                } else if (state.currentUnitNumber > 0 && state.currentUnitTitle.isNotBlank()) {
                    stringResource(
                        R.string.unit_result_replay_current_unit,
                        state.currentUnitNumber,
                        state.currentUnitTitle
                    )
                } else stringResource(R.string.unit_result_replay_notice)
            state.openedUnitNumber > 0 && state.openedUnitTitle.isNotBlank() &&
                state.openedUnitGoalTitle.isNotBlank() -> stringResource(
                    R.string.unit_result_next_unit_opened,
                    state.passedCriteriaCount,
                    state.criteria.size,
                    state.openedUnitNumber,
                    state.openedUnitTitle,
                    state.openedUnitGoalTitle
                )
            state.openedGoalAssessmentTitle.isNotBlank() && state.completedUnitCount > 0 -> stringResource(
                R.string.unit_result_goal_units_completed,
                state.completedUnitCount,
                state.openedGoalAssessmentTitle
            )
            state.openedGoalAssessmentTitle.isNotBlank() -> stringResource(
                R.string.unit_result_goal_assessment_opened,
                state.openedGoalAssessmentTitle
            )
            state.isUnavailable || state.presentation == UnitResultPresentation.INSUFFICIENT_EVIDENCE -> explanation
            else -> state.feedback.ifBlank { fallbackFeedback }
        }
    UnitResultScreen(
        state = state,
        onBack = onBack,
        onContinuePath = onContinuePath,
        onReplayUnit = onReplayUnit,
        onRetryUnit = onRetryUnit,
        onReviewLesson = onReviewLesson,
        onRetry = viewModel::retry,
        modifier = modifier,
        onRetrySave = viewModel::retrySave,
        explanation = explanation,
        criteriaHeading = heading,
        feedback = resolvedFeedback
    )
}

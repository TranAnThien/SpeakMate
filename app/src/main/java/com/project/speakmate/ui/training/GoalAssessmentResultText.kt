package com.project.speakmate.ui.training

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.ui.components.assessment.insufficientEvidenceDescriptionRes
import com.project.speakmate.ui.components.assessment.practiceSaveFailureText
import com.project.speakmate.ui.training.state.GoalAssessmentPresentation
import com.project.speakmate.ui.training.state.GoalAssessmentResultUiState

@Composable
fun rememberGoalAssessmentResultTitle(state: GoalAssessmentResultUiState): String =
    when (state.presentation) {
        GoalAssessmentPresentation.PROCESSING -> stringResource(R.string.goal_assessment_grading_title)
        GoalAssessmentPresentation.PATH_COMPLETED ->
            stringResource(R.string.goal_assessment_completed_level_title, state.level.name)
        GoalAssessmentPresentation.REPLAY_COMPLETED ->
            stringResource(
                if (state.isReplay) R.string.goal_assessment_replay_title
                else R.string.goal_assessment_pass_title
            )
        GoalAssessmentPresentation.NEXT_GOAL -> stringResource(R.string.goal_assessment_pass_title)
        GoalAssessmentPresentation.PARTIAL -> stringResource(R.string.unit_result_partial)
        GoalAssessmentPresentation.FAIL_REQUIRED_ACTION -> stringResource(R.string.goal_assessment_actions_failed_title)
        GoalAssessmentPresentation.FAIL_CRITERIA -> stringResource(R.string.goal_assessment_failed_title)
        else -> stringResource(R.string.unit_result_insufficient)
    }

@Composable
fun rememberGoalAssessmentResultDescription(state: GoalAssessmentResultUiState): String {
    val criteriaCount = state.passedCriteriaCount
    val actionCount = state.completedActionCount
    val totalActions = state.resultActions.size
    return when (state.presentation) {
        GoalAssessmentPresentation.PROCESSING -> stringResource(R.string.goal_assessment_grading_description)
        GoalAssessmentPresentation.PATH_COMPLETED ->
            stringResource(R.string.goal_assessment_completed_goals, state.goalCount, state.goalCount)
        GoalAssessmentPresentation.PARTIAL ->
            stringResource(R.string.goal_assessment_partial_summary, criteriaCount, actionCount, totalActions)
        GoalAssessmentPresentation.FAIL_CRITERIA ->
            stringResource(R.string.goal_assessment_failed_summary, criteriaCount)
        GoalAssessmentPresentation.FAIL_REQUIRED_ACTION ->
            stringResource(R.string.goal_assessment_missing_actions_summary, criteriaCount, totalActions - actionCount)
        GoalAssessmentPresentation.INSUFFICIENT_EVIDENCE ->
            stringResource(
                insufficientEvidenceDescriptionRes(
                    reason = state.insufficientReason,
                    fallbackRes = R.string.goal_assessment_insufficient_summary,
                    isSavedUnassessed = state.isSaved
                )
            )
        GoalAssessmentPresentation.REPLAY_COMPLETED ->
            if (state.isReplay) {
                stringResource(
                    when {
                        state.isSaved -> R.string.goal_assessment_replay_saved_summary
                        state.isSaving -> R.string.goal_assessment_replay_pending_summary
                        else -> R.string.goal_assessment_replay_unconfirmed_summary
                    }
                )
            } else {
                stringResource(
                    R.string.goal_assessment_pass_summary,
                    criteriaCount,
                    actionCount,
                    totalActions,
                    stringResource(
                        if (state.isSaved) R.string.goal_assessment_result_saved
                        else R.string.goal_assessment_result_graded
                    )
                )
            }
        else -> stringResource(
            R.string.goal_assessment_pass_summary,
            criteriaCount,
            actionCount,
            totalActions,
            stringResource(R.string.goal_assessment_result_saved)
        )
    }
}

@Composable
fun rememberGoalAssessmentResultFeedbackTitle(state: GoalAssessmentResultUiState): String =
    when {
        state.isSaveFailed && !state.canRetrySave -> stringResource(R.string.completion_save_blocked_title)
        state.isSaving && state.isSaveFailed -> stringResource(R.string.goal_assessment_confirming_save_title)
        state.isSaveFailed -> stringResource(R.string.goal_assessment_awaiting_save_title)
        state.isReadingProgress -> stringResource(R.string.goal_assessment_reading_progress_title)
        state.hasLoadError -> stringResource(R.string.goal_assessment_progress_error_title)
        state.presentation == GoalAssessmentPresentation.INSUFFICIENT_EVIDENCE ->
            stringResource(
                if (state.isSaved) R.string.goal_assessment_insufficient_feedback_title
                else R.string.goal_assessment_saving_history_title
            )
        state.presentation == GoalAssessmentPresentation.NEXT_GOAL ->
            stringResource(R.string.goal_assessment_next_goal_named, state.nextGoalTitle)
        state.presentation == GoalAssessmentPresentation.PATH_COMPLETED ->
            stringResource(R.string.goal_assessment_path_completed_feedback_title)
        state.isReplay -> stringResource(R.string.goal_assessment_replay_feedback_title)
        !state.isSaved && state.presentation == GoalAssessmentPresentation.REPLAY_COMPLETED ->
            stringResource(R.string.goal_assessment_awaiting_save_title)
        state.presentation == GoalAssessmentPresentation.PARTIAL ->
            stringResource(R.string.goal_assessment_partial_feedback_title)
        state.presentation == GoalAssessmentPresentation.FAIL_REQUIRED_ACTION ->
            stringResource(R.string.goal_assessment_actions_feedback_title)
        else -> stringResource(R.string.goal_assessment_progress_kept_title)
    }

@Composable
fun rememberGoalAssessmentResultFeedback(state: GoalAssessmentResultUiState): String =
    when {
        state.isSaveFailed && state.isSaving -> stringResource(R.string.goal_assessment_confirming_save_description)
        state.isSaveFailed -> practiceSaveFailureText(state.saveFailure)
        state.isReadingProgress -> stringResource(R.string.goal_assessment_reading_progress_description)
        state.hasLoadError -> stringResource(R.string.goal_assessment_progress_error_description)
        state.presentation == GoalAssessmentPresentation.INSUFFICIENT_EVIDENCE ->
            stringResource(R.string.goal_assessment_insufficient_feedback)
        !state.isSaved && state.presentation == GoalAssessmentPresentation.REPLAY_COMPLETED ->
            stringResource(R.string.goal_assessment_awaiting_save_description)
        state.presentation == GoalAssessmentPresentation.NEXT_GOAL ->
            stringResource(R.string.goal_assessment_next_goal_feedback)
        state.presentation == GoalAssessmentPresentation.PATH_COMPLETED ->
            stringResource(R.string.goal_assessment_completed_feedback)
        state.isReplay -> stringResource(R.string.goal_assessment_replay_feedback)
        state.presentation == GoalAssessmentPresentation.PARTIAL ->
            stringResource(R.string.goal_assessment_partial_feedback)
        state.presentation == GoalAssessmentPresentation.FAIL_REQUIRED_ACTION ->
            stringResource(R.string.goal_assessment_actions_feedback)
        else -> stringResource(R.string.goal_assessment_failed_feedback)
    }

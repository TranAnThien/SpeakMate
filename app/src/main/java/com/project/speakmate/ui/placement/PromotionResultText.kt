package com.project.speakmate.ui.placement

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.domain.model.ReassessmentTransition
import com.project.speakmate.domain.model.ReassessmentStep
import com.project.speakmate.domain.rules.PlacementRules
import com.project.speakmate.ui.placement.state.PromotionResultUiState

@Composable
fun rememberPromotionResultTitle(state: PromotionResultUiState): String {
    val transition = state.transition
    return stringResource(
        when {
            transition is ReassessmentTransition.Promoted && !state.isResultSaved ->
                R.string.promotion_runtime_save_title
            transition is ReassessmentTransition.Promoted -> R.string.promotion_runtime_promoted_title
            transition is ReassessmentTransition.NotPromoted -> R.string.promotion_runtime_maintained_title
            transition is ReassessmentTransition.Stopped ->
                when (transition.reason) {
                    ReassessmentTransition.StopReason.TECHNICAL_RETRY_LIMIT -> R.string.promotion_retry_limit_title
                    ReassessmentTransition.StopReason.NO_TASK_AVAILABLE -> R.string.assessment_content_missing_title
                    else -> R.string.promotion_step_changed_title
                }
            transition is ReassessmentTransition.NotEligible ->
                when (transition.reason) {
                    ReassessmentTransition.EligibilityReason.HIGHEST_LEVEL -> R.string.assessment_b2_terminal_title
                    ReassessmentTransition.EligibilityReason.PATH_NOT_COMPLETED ->
                        R.string.promotion_path_incomplete_title
                    ReassessmentTransition.EligibilityReason.LEVEL_NOT_ASSESSED ->
                        R.string.promotion_runtime_not_eligible
                }
            else -> R.string.promotion_insufficient_compact_title
        },
        if (transition is ReassessmentTransition.NotPromoted) state.currentLevel.name else state.nextLevel.name
    )
}

@Composable
fun rememberPromotionResultDescription(state: PromotionResultUiState): String {
    val transition = state.transition
    if (state.isSaveFailed) return stringResource(R.string.promotion_save_failed_description)
    if (transition is ReassessmentTransition.RetryTask) {
        return stringResource(
            R.string.promotion_step_insufficient_description,
            if (transition.state.step == ReassessmentStep.CURRENT_CONFIRMATION) {
                state.currentLevel.name
            } else state.nextLevel.name,
            stringResource(
                if (transition.state.step == ReassessmentStep.NEXT_PROBE) R.string.placement_role_probe
                else R.string.placement_role_confirmation
            )
        )
    }
    if (transition is ReassessmentTransition.Stopped &&
        transition.reason == ReassessmentTransition.StopReason.TECHNICAL_RETRY_LIMIT) {
        return stringResource(R.string.promotion_runtime_retry_limit, PlacementRules.MAX_TECHNICAL_RETRIES)
    }
    return stringResource(
        when (transition) {
            is ReassessmentTransition.Promoted ->
                if (state.isResultSaved) R.string.promotion_runtime_promoted_description
                else R.string.promotion_runtime_qualified_description
            is ReassessmentTransition.NotPromoted -> R.string.promotion_runtime_maintained_description
            is ReassessmentTransition.Stopped ->
                if (transition.reason == ReassessmentTransition.StopReason.NO_TASK_AVAILABLE)
                    R.string.assessment_content_missing
                else R.string.promotion_step_changed_description
            is ReassessmentTransition.NotEligible ->
                when (transition.reason) {
                    ReassessmentTransition.EligibilityReason.HIGHEST_LEVEL ->
                        R.string.promotion_highest_level_description
                    ReassessmentTransition.EligibilityReason.LEVEL_NOT_ASSESSED -> R.string.assessment_not_assessed
                    ReassessmentTransition.EligibilityReason.PATH_NOT_COMPLETED ->
                        R.string.promotion_path_incomplete_description
                }
            else -> R.string.promotion_runtime_not_eligible_description
        },
        state.currentLevel.name,
        state.nextLevel.name
    )
}

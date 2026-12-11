package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PlacementRole
import com.project.speakmate.domain.model.ReassessmentTransition
import com.project.speakmate.domain.rules.PlacementRules
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.placement.state.PromotionResultUiState
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.utils.AppConstant

@Composable
fun PromotionResultContent(
    state: PromotionResultUiState,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {}
) {
    val transition = state.transition
    val isPromoted = transition is ReassessmentTransition.Promoted
    val isMaintained = transition is ReassessmentTransition.NotPromoted
    val isRetryLimit = transition is ReassessmentTransition.Stopped &&
        transition.reason == ReassessmentTransition.StopReason.TECHNICAL_RETRY_LIMIT
    val hasResult = isPromoted || isMaintained || transition is ReassessmentTransition.RetryTask || isRetryLimit
    val isFailure = state.isSaveFailed || transition is ReassessmentTransition.Stopped && !isRetryLimit
    StatusContent(
        title = rememberPromotionResultTitle(state),
        description = rememberPromotionResultDescription(state),
        titleTextAlign = TextAlign.Center,
        descriptionTextAlign = TextAlign.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier,
        illustration = {
            AnimatedMascot(
                animation = when {
                    isFailure -> MascotAnimation.NETWORK_ERROR
                    isPromoted -> MascotAnimation.RESULT_PASS
                    else -> MascotAnimation.CALL_MASCOT
                },
                modifier = Modifier.size(160.dp),
                marker = when {
                    isFailure || isPromoted -> null
                    isMaintained || transition is ReassessmentTransition.NotEligible ->
                        AppConstant.CALL_MASCOT_IDLE_MARKER
                    else -> AppConstant.CALL_MASCOT_MUTED_MARKER
                },
                fallbackRes = when {
                    isFailure -> R.drawable.img_call_error
                    transition is ReassessmentTransition.RetryTask || isRetryLimit -> R.drawable.img_call_muted
                    else -> R.drawable.img_placement_mascot
                }
            )
        },
        actions = {
            if (isMaintained || isPromoted && state.isResultSaved) {
                PlacementBadge(
                    text = stringResource(
                        R.string.training_speaking_level,
                        if (isPromoted) state.nextLevel.name else state.currentLevel.name
                    )
                )
            }
            if (hasResult) {
                DetailText(text = stringResource(R.string.placement_result_disclaimer), textAlign = TextAlign.Center)
            }
            if (state.isSaveFailed) {
                DetailText(
                    text = stringResource(R.string.promotion_save_failed_status),
                    color = DesignColor.Error,
                    textAlign = TextAlign.Center
                )
            }
            actions()
        }
    )
}

@Composable
private fun PlacementBadge(text: String, modifier: Modifier = Modifier) {
    CaptionText(
        text = text,
        modifier =
            modifier
                .background(DesignColor.PrimaryContainer, RoundedCornerShape(100.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
        color = DesignColor.Primary,
        style = DesignTypography.Badge
    )
}

@Composable
private fun rememberPromotionResultTitle(state: PromotionResultUiState): String {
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
private fun rememberPromotionResultDescription(state: PromotionResultUiState): String {
    val transition = state.transition
    if (state.isSaveFailed) return stringResource(R.string.promotion_save_failed_description)
    if (transition is ReassessmentTransition.RetryTask) {
        val step = transition.state.step
        return stringResource(
            R.string.promotion_step_insufficient_description,
            if (step.isNextLevel) state.nextLevel.name else state.currentLevel.name,
            stringResource(
                if (step.role == PlacementRole.PROBE) R.string.placement_role_probe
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

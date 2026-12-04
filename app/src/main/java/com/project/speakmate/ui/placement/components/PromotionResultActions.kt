package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.ReassessmentTransition
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.placement.state.PromotionResultUiState

@Composable
fun PromotionResultActions(
    state: PromotionResultUiState,
    onOpenPromotedPath: () -> Unit,
    onReturnToCurrentPath: () -> Unit,
    onRetryAssessment: () -> Unit,
    onRetrySave: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPromoted = state.transition is ReassessmentTransition.Promoted
    val canRetry = state.transition is ReassessmentTransition.RetryTask && state.canRetryAssessment
    val primaryText = when {
        state.isSaveFailed -> stringResource(R.string.unit_result_retry_save)
        isPromoted && !state.isResultSaved -> stringResource(R.string.placement_saving)
        isPromoted -> stringResource(R.string.promotion_open_path, state.nextLevel.name)
        canRetry -> stringResource(R.string.promotion_retry_assessment)
        state.transition is ReassessmentTransition.NotPromoted ->
            stringResource(R.string.promotion_return_to_path, state.currentLevel.name)
        else -> stringResource(R.string.goal_assessment_return_to_path)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PrimaryButton(
            text = primaryText,
            onClick = when {
                state.isSaveFailed -> onRetrySave
                isPromoted -> onOpenPromotedPath
                canRetry -> onRetryAssessment
                else -> onReturnToCurrentPath
            },
            enabled = !state.isSaving && (!isPromoted || state.isResultSaved || state.isSaveFailed),
            isLoading = state.isSaving
        )
        when {
            state.isSaveFailed -> SecondaryButton(
                text = stringResource(R.string.promotion_exit_without_saving),
                onClick = onReturnToCurrentPath
            )
            isPromoted && state.isResultSaved -> SecondaryButton(
                text = stringResource(R.string.assessment_view_profile),
                onClick = onOpenProfile
            )
            canRetry -> SecondaryButton(
                text = stringResource(R.string.promotion_return_to_path, state.currentLevel.name),
                onClick = onReturnToCurrentPath
            )
        }
    }
}

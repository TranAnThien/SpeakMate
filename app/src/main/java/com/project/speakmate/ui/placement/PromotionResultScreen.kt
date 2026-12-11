package com.project.speakmate.ui.placement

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
import com.project.speakmate.domain.model.ReassessmentTransition
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.placement.components.PromotionResultContent
import com.project.speakmate.ui.placement.state.PromotionResultUiState
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun PromotionResultScreen(
    state: PromotionResultUiState,
    onExit: () -> Unit,
    onRetryAssessment: () -> Unit,
    modifier: Modifier = Modifier,
    onRetrySave: () -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    val isPromoted = state.transition is ReassessmentTransition.Promoted
    val actions: @Composable () -> Unit = {
        PromotionResultActions(
            state = state,
            onExit = onExit,
            onRetryAssessment = onRetryAssessment,
            onRetrySave = onRetrySave,
            onOpenProfile = onOpenProfile,
            modifier = Modifier.fillMaxWidth()
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
    ) {
        val shouldShowHeader =
            when (val transition = state.transition) {
                is ReassessmentTransition.Promoted -> !state.isResultSaved
                is ReassessmentTransition.NotEligible -> true
                is ReassessmentTransition.Stopped ->
                    transition.reason != ReassessmentTransition.StopReason.TECHNICAL_RETRY_LIMIT
                else -> false
            }
        if (shouldShowHeader) {
            BackAppBar(title = stringResource(R.string.promotion_header), onBack = onExit)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            PromotionResultContent(
                state = state,
                modifier = Modifier.fillMaxWidth(),
                actions = { if (!isPromoted) actions() }
            )
        }
        if (isPromoted) {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) { actions() }
        }
    }
}

@Composable
private fun PromotionResultActions(
    state: PromotionResultUiState,
    onExit: () -> Unit,
    onRetryAssessment: () -> Unit,
    onRetrySave: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPromoted = state.transition is ReassessmentTransition.Promoted
    val canRetry = state.transition is ReassessmentTransition.RetryTask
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
                canRetry -> onRetryAssessment
                else -> onExit
            },
            enabled = !state.isSaving && (!isPromoted || state.isResultSaved || state.isSaveFailed),
            isLoading = state.isSaving
        )
        when {
            state.isSaveFailed -> SecondaryButton(
                text = stringResource(R.string.promotion_exit_without_saving),
                onClick = onExit
            )
            isPromoted && state.isResultSaved -> SecondaryButton(
                text = stringResource(R.string.assessment_view_profile),
                onClick = onOpenProfile
            )
            canRetry -> SecondaryButton(
                text = stringResource(R.string.promotion_return_to_path, state.currentLevel.name),
                onClick = onExit
            )
        }
    }
}

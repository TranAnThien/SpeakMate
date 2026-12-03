package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.ReassessmentTransition
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.placement.rememberPromotionResultDescription
import com.project.speakmate.ui.placement.rememberPromotionResultTitle
import com.project.speakmate.ui.placement.state.PromotionResultUiState
import com.project.speakmate.ui.theme.DesignColor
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

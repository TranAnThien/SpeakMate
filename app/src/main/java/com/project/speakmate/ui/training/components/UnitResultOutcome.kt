package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.project.speakmate.R
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.HeadingText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.ui.training.state.UnitResultPresentation
import com.project.speakmate.utils.AppConstant

@Composable
fun UnitResultOutcome(
    presentation: UnitResultPresentation,
    explanation: String,
    modifier: Modifier = Modifier,
    passedCriteriaCount: Int = 0,
    criteriaCount: Int = 0,
    gradingTitle: String = stringResource(R.string.unit_result_grading_title)
) {
    if (presentation == UnitResultPresentation.PROCESSING) {
        StatusContent(
            title = gradingTitle,
            description = explanation,
            titleTextAlign = TextAlign.Center,
            descriptionTextAlign = TextAlign.Center,
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
            illustration = {
                AnimatedMascot(
                    animation = MascotAnimation.CALL_MASCOT,
                    marker = AppConstant.CALL_MASCOT_THINKING_MARKER,
                    fallbackRes = R.drawable.img_call_processing,
                    modifier = Modifier.size(240.dp),
                    iterations = LottieConstants.IterateForever
                )
            },
            actions = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpeakMateLoadingIndicator(size = 16.dp, strokeWidth = 1.dp)
                    DetailText(text = stringResource(R.string.unit_result_grading_status))
                }
            }
        )
        return
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeadingText(
            text = when (presentation) {
                UnitResultPresentation.PASS -> stringResource(
                    R.string.unit_result_passed_criteria,
                    passedCriteriaCount,
                    criteriaCount
                )
                UnitResultPresentation.PARTIAL -> stringResource(R.string.unit_result_partial)
                UnitResultPresentation.FAIL_REQUIRED_ACTION -> stringResource(R.string.unit_result_missing_action)
                UnitResultPresentation.FAIL_CRITERIA -> stringResource(R.string.placement_not_passed)
                else -> stringResource(R.string.unit_result_insufficient)
            },
            modifier = Modifier.weight(1f),
            style = DesignTypography.CallTimer,
            color = DesignColor.Text
        )
        AnimatedMascot(
            animation = if (presentation == UnitResultPresentation.PASS) {
                MascotAnimation.RESULT_PASS
            } else MascotAnimation.RESULT_ENCOURAGE,
            modifier = Modifier.size(144.dp)
        )
    }
}

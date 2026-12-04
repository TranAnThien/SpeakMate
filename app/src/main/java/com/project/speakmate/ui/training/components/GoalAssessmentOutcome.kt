package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.ui.training.state.GoalAssessmentPresentation

@Composable
fun GoalAssessmentOutcome(
    presentation: GoalAssessmentPresentation,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val isProcessing = presentation == GoalAssessmentPresentation.PROCESSING
    val isPassed = presentation == GoalAssessmentPresentation.NEXT_GOAL ||
        presentation == GoalAssessmentPresentation.PATH_COMPLETED ||
        presentation == GoalAssessmentPresentation.REPLAY_COMPLETED
    val surface = when (presentation) {
        GoalAssessmentPresentation.NEXT_GOAL,
        GoalAssessmentPresentation.PATH_COMPLETED,
        GoalAssessmentPresentation.REPLAY_COMPLETED -> DesignColor.SuccessContainer
        GoalAssessmentPresentation.FAIL_CRITERIA,
        GoalAssessmentPresentation.FAIL_REQUIRED_ACTION -> DesignColor.ErrorSurface
        GoalAssessmentPresentation.PARTIAL -> DesignColor.WarningContainer
        else -> DesignColor.SurfaceContainerHigh
    }
    val contentColor = when {
        isPassed -> DesignColor.OnSuccessContainer
        presentation == GoalAssessmentPresentation.PARTIAL -> DesignColor.OnWarningContainer
        presentation == GoalAssessmentPresentation.FAIL_CRITERIA ||
            presentation == GoalAssessmentPresentation.FAIL_REQUIRED_ACTION -> DesignColor.Error
        else -> DesignColor.Text
    }
    val content: @Composable () -> Unit = {
        StatusContent(
            title = title,
            description = description,
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            titleTextAlign = TextAlign.Center,
            descriptionTextAlign = TextAlign.Center,
            descriptionStyle = DesignTypography.Detail,
            titleColor = contentColor,
            descriptionColor = if (isProcessing) DesignColor.Muted else contentColor,
            illustration = {
                AnimatedMascot(
                    animation = when {
                        isProcessing || presentation == GoalAssessmentPresentation.INSUFFICIENT_EVIDENCE ->
                            MascotAnimation.ASSESSING
                        isPassed -> MascotAnimation.RESULT_PASS
                        else -> MascotAnimation.RESULT_ENCOURAGE
                    },
                    modifier = Modifier.size(240.dp),
                    iterations = if (isProcessing) LottieConstants.IterateForever else 1
                )
                if (isProcessing) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpeakMateLoadingIndicator(size = 16.dp, strokeWidth = 1.dp)
                        DetailText(text = stringResource(R.string.unit_result_grading_status))
                    }
                }
            }
        )
    }
    if (isProcessing) {
        Box(modifier = modifier) { content() }
    } else {
        SpeakMateCard(
            modifier = modifier,
            backgroundColor = surface,
            contentPadding = 24.dp
        ) {
            content()
        }
    }
}

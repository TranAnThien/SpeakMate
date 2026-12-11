package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.project.speakmate.ui.components.state.ProcessingStatusRow
import com.project.speakmate.ui.components.state.StatusContent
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
    val (surface, contentColor, mascot) =
        when (presentation) {
            GoalAssessmentPresentation.NEXT_GOAL,
            GoalAssessmentPresentation.PATH_COMPLETED,
            GoalAssessmentPresentation.PASSED ->
                Triple(DesignColor.SuccessContainer, DesignColor.OnSuccessContainer, MascotAnimation.RESULT_PASS)
            GoalAssessmentPresentation.PARTIAL ->
                Triple(DesignColor.WarningContainer, DesignColor.OnWarningContainer, MascotAnimation.RESULT_ENCOURAGE)
            GoalAssessmentPresentation.FAIL_CRITERIA,
            GoalAssessmentPresentation.FAIL_REQUIRED_ACTION ->
                Triple(DesignColor.ErrorSurface, DesignColor.Error, MascotAnimation.RESULT_ENCOURAGE)
            GoalAssessmentPresentation.PROCESSING,
            GoalAssessmentPresentation.INSUFFICIENT_EVIDENCE ->
                Triple(DesignColor.SurfaceContainerHigh, DesignColor.Text, MascotAnimation.ASSESSING)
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
                    animation = mascot,
                    modifier = Modifier.size(240.dp),
                    iterations = if (isProcessing) LottieConstants.IterateForever else 1
                )
                if (isProcessing) {
                    ProcessingStatusRow(text = stringResource(R.string.unit_result_grading_status))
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

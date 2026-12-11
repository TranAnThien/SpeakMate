package com.project.speakmate.ui.placement

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.ReassessmentStep
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.text.BodyText
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.placement.components.AssessmentIntroductionContent
import com.project.speakmate.ui.placement.state.PromotionIntroductionUiState
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun PromotionIntroductionScreen(
    state: PromotionIntroductionUiState,
    onBack: () -> Unit,
    onStartAssessment: () -> Unit,
    onReturnToPath: () -> Unit,
    modifier: Modifier = Modifier
) {
    AssessmentIntroductionContent(
        appBarTitle = stringResource(R.string.promotion_header),
        eyebrow = stringResource(R.string.assessment_completed_path, state.currentLevel.name),
        title =
            stringResource(
                R.string.promotion_runtime_introduction_title,
                state.currentLevel.name,
                state.nextLevel.name
            ),
        overviewTitle = stringResource(R.string.assessment_each_call_heading),
        overviewDescription =
            stringResource(
                R.string.promotion_runtime_introduction_description,
                state.currentLevel.name,
                state.nextLevel.name
            ),
        onBack = onBack,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
        contentSpacing = 12.dp,
        footerBackground = DesignColor.Surface,
        footerPadding = PaddingValues(16.dp),
        detailCardContent = {
            TitleText(text = stringResource(R.string.promotion_runtime_condition_title))
            BodyText(
                text =
                    stringResource(
                        R.string.promotion_runtime_condition_description,
                        state.currentLevel.name,
                        state.nextLevel.name
                    ),
                color = DesignColor.Muted
            )
            DetailText(text = stringResource(R.string.placement_result_disclaimer))
        },
        extraContent = {
            PromotionStepsCard(currentLevel = state.currentLevel, nextLevel = state.nextLevel)
        },
        footerContent = {
            PrimaryButton(text = stringResource(R.string.placement_start), onClick = onStartAssessment)
            SecondaryButton(text = stringResource(R.string.goal_assessment_return_to_path), onClick = onReturnToPath)
        }
    )
}

@Composable
private fun PromotionStepsCard(
    currentLevel: SpeakingLevel,
    nextLevel: SpeakingLevel,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TitleText(text = stringResource(R.string.promotion_steps_heading))
        ReassessmentStep.entries.forEachIndexed { index, step ->
            val levelName = if (step.isNextLevel) nextLevel.name else currentLevel.name
            SpeakMateCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_training_flag),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = DesignColor.Tertiary
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BodyText(text = stringResource(getPromotionStepTitleRes(step), levelName))
                        DetailText(text = stringResource(getPromotionStepDescriptionRes(step)))
                    }
                    CaptionText(
                        text = stringResource(R.string.promotion_step_caption, index + 1),
                        style = DesignTypography.Badge,
                        color = DesignColor.OnWarningContainer,
                        modifier =
                            Modifier.background(DesignColor.WarningContainer, RoundedCornerShape(12.dp))
                                .padding(8.dp)
                    )
                }
            }
        }
    }
}

@StringRes
private fun getPromotionStepTitleRes(step: ReassessmentStep): Int =
    when (step) {
        ReassessmentStep.CURRENT_CONFIRMATION -> R.string.promotion_runtime_current_confirmation
        ReassessmentStep.NEXT_PROBE -> R.string.promotion_runtime_next_probe
        ReassessmentStep.NEXT_CONFIRMATION -> R.string.promotion_runtime_next_confirmation
    }

@StringRes
private fun getPromotionStepDescriptionRes(step: ReassessmentStep): Int =
    when (step) {
        ReassessmentStep.CURRENT_CONFIRMATION -> R.string.promotion_current_confirmation_description
        ReassessmentStep.NEXT_PROBE -> R.string.promotion_probe_step_description
        ReassessmentStep.NEXT_CONFIRMATION -> R.string.promotion_confirmation_step_description
    }

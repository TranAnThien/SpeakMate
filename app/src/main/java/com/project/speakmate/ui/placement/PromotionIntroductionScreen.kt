package com.project.speakmate.ui.placement

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.ReassessmentStep
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.text.BodyText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.placement.components.AssessmentIntroductionContent
import com.project.speakmate.ui.placement.components.PromotionStepsCard
import com.project.speakmate.ui.placement.state.PromotionIntroductionUiState
import com.project.speakmate.ui.placement.state.PromotionStepUiState
import com.project.speakmate.ui.theme.DesignColor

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
            PromotionStepsCard(
                steps =
                    ReassessmentStep.entries.mapIndexed { index, step ->
                        PromotionStepUiState(
                            id = step.name,
                            number = index + 1,
                            text =
                                stringResource(
                                    when (step) {
                                        ReassessmentStep.CURRENT_CONFIRMATION ->
                                            R.string.promotion_runtime_current_confirmation
                                        ReassessmentStep.NEXT_PROBE -> R.string.promotion_runtime_next_probe
                                        ReassessmentStep.NEXT_CONFIRMATION ->
                                            R.string.promotion_runtime_next_confirmation
                                    },
                                    if (step == ReassessmentStep.CURRENT_CONFIRMATION) state.currentLevel.name
                                    else state.nextLevel.name
                                ),
                            description = stringResource(
                                when (step) {
                                    ReassessmentStep.CURRENT_CONFIRMATION ->
                                        R.string.promotion_current_confirmation_description
                                    ReassessmentStep.NEXT_PROBE -> R.string.promotion_probe_step_description
                                    ReassessmentStep.NEXT_CONFIRMATION ->
                                        R.string.promotion_confirmation_step_description
                                }
                            )
                        )
                    }
            )
        },
        footerContent = {
            PrimaryButton(text = stringResource(R.string.placement_start), onClick = onStartAssessment)
            SecondaryButton(text = stringResource(R.string.goal_assessment_return_to_path), onClick = onReturnToPath)
        }
    )
}

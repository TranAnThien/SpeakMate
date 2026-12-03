package com.project.speakmate.ui.placement

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.card.AssessmentCriterionCard
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.placement.components.PlacementSaveStatusCard
import com.project.speakmate.ui.placement.state.PlacementResultUiState
import com.project.speakmate.ui.placement.state.PlacementSkillUiState
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.utils.AppConstant

@Composable
fun PlacementResultScreen(
    state: PlacementResultUiState,
    onBack: () -> Unit,
    onStartTrainingPath: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
    ) {
        BackAppBar(title = stringResource(R.string.placement_result_title), onBack = onBack, isClose = true)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlacementLevelCard(level = state.level, taskResult = state.taskResult)
            PlacementSaveStatusCard(
                level = state.level,
                isResultSaved = state.isResultSaved,
                hasSaveFailed = state.saveFailed
            )
            TitleText(
                text = stringResource(
                    R.string.assessment_criteria_count,
                    listOf(state.range, state.accuracy, state.fluency, state.interaction, state.coherence)
                        .count { it.hasPassed }
                )
            )
            PlacementSkillCard(title = stringResource(R.string.placement_skill_range), state = state.range)
            PlacementSkillCard(title = stringResource(R.string.placement_skill_accuracy), state = state.accuracy)
            PlacementSkillCard(title = stringResource(R.string.placement_skill_fluency), state = state.fluency)
            PlacementSkillCard(title = stringResource(R.string.placement_skill_interaction), state = state.interaction)
            PlacementSkillCard(title = stringResource(R.string.placement_skill_coherence), state = state.coherence)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            PrimaryButton(
                text = if (state.isResultSaved) {
                    stringResource(R.string.placement_start_level_path, state.level.name)
                } else {
                    stringResource(
                        if (state.isSavingResult) R.string.placement_awaiting_save
                        else R.string.placement_retry_save
                    )
                },
                onClick = onStartTrainingPath,
                enabled = !state.isSavingResult,
                isLoading = state.isSavingResult
            )
        }
    }
}

@Composable
private fun PlacementLevelCard(level: SpeakingLevel, taskResult: AssessmentResult?) {
    val isPartial = level == SpeakingLevel.A1 && taskResult == AssessmentResult.PARTIAL
    val hasFailed = level == SpeakingLevel.A1 && taskResult == AssessmentResult.FAIL
    SpeakMateCard(
        backgroundColor = when {
            isPartial -> DesignColor.WarningContainer
            hasFailed -> DesignColor.SurfaceContainerHigh
            else -> DesignColor.SuccessContainer
        },
        contentPadding = 24.dp
    ) {
        StatusContent(
            title = stringResource(
                if (level == SpeakingLevel.A1) R.string.placement_start_at_a1
                else R.string.placement_estimated_level,
                level.name
            ),
            description = stringResource(
                when {
                    isPartial -> R.string.placement_a1_partial_description
                    hasFailed -> R.string.placement_a1_failed_description
                    level == SpeakingLevel.A1 && taskResult == AssessmentResult.PASS ->
                        R.string.placement_a1_passed_description
                    else -> R.string.placement_estimate_disclaimer
                }
            ),
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            titleColor = when {
                isPartial -> DesignColor.OnWarningContainer
                hasFailed -> DesignColor.Text
                else -> DesignColor.OnSuccessContainer
            },
            titleTextAlign = TextAlign.Center,
            descriptionStyle = DesignTypography.Detail,
            descriptionColor = when {
                isPartial -> DesignColor.OnWarningContainer
                hasFailed -> DesignColor.Muted
                else -> DesignColor.OnSuccessContainer
            },
            descriptionTextAlign = TextAlign.Center,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            illustration = {
                AnimatedMascot(
                    animation = when {
                        isPartial -> MascotAnimation.CALL_MASCOT
                        hasFailed -> MascotAnimation.ASSESSING
                        else -> MascotAnimation.RESULT_PASS
                    },
                    modifier = Modifier.size(160.dp),
                    marker = if (isPartial) AppConstant.CALL_MASCOT_SPEAKING_MARKER else null,
                    fallbackRes = if (isPartial) R.drawable.img_call_speaking else {
                        if (hasFailed) MascotAnimation.ASSESSING.fallbackRes
                        else MascotAnimation.RESULT_PASS.fallbackRes
                    }
                )
                Spacer(Modifier.height(12.dp))
            }
        )
    }
}

@Composable
private fun PlacementSkillCard(title: String, state: PlacementSkillUiState) {
    AssessmentCriterionCard(
        title = title,
        description = state.feedback.ifBlank {
            stringResource(
                if (state.hasPassed) R.string.placement_criterion_met_feedback
                else R.string.placement_criterion_unmet_feedback
            )
        },
        statusLabel = stringResource(
            if (state.hasPassed) R.string.placement_passed else R.string.placement_not_passed
        ),
        statusColor = if (state.hasPassed) DesignColor.Success else DesignColor.Error,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 16.dp
    )
}

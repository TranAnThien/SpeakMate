package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.assessment.AssessmentActionRow
import com.project.speakmate.ui.components.assessment.AssessmentCriterionType
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.UnitResultActionUiState
import com.project.speakmate.ui.training.state.UnitResultCriterionUiState
import com.project.speakmate.ui.training.state.UnitResultEvaluation

@Composable
fun GoalAssessmentResultDetails(
    actions: List<UnitResultActionUiState>,
    criteria: List<UnitResultCriterionUiState>,
    isInsufficientEvidence: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TitleText(
            text = if (isInsufficientEvidence) {
                stringResource(R.string.goal_assessment_actions_unassessed)
            } else {
                stringResource(
                    R.string.goal_assessment_actions_result,
                    actions.count { it.evaluation == UnitResultEvaluation.PASSED },
                    actions.size
                )
            }
        )
        actions.forEachIndexed { index, action ->
            key(index, action.id) {
                SpeakMateCard {
                    AssessmentActionRow(
                        text = action.text,
                        statusLabel = stringResource(
                            when (action.evaluation) {
                                UnitResultEvaluation.PASSED -> R.string.unit_result_action_completed
                                UnitResultEvaluation.NOT_PASSED -> R.string.goal_assessment_action_incomplete
                                UnitResultEvaluation.NOT_EVALUATED -> R.string.home_unassessed
                            }
                        ),
                        iconRes = when (action.evaluation) {
                            UnitResultEvaluation.PASSED -> R.drawable.ic_placement_passed
                            UnitResultEvaluation.NOT_PASSED -> R.drawable.ic_placement_failed
                            UnitResultEvaluation.NOT_EVALUATED -> R.drawable.ic_training_result_unknown
                        },
                        statusColor = when (action.evaluation) {
                            UnitResultEvaluation.PASSED -> DesignColor.Success
                            UnitResultEvaluation.NOT_PASSED -> DesignColor.Error
                            UnitResultEvaluation.NOT_EVALUATED -> DesignColor.Muted
                        },
                        iconBackground = DesignColor.Surface
                    )
                }
            }
        }
        TitleText(
            text = if (isInsufficientEvidence) {
                stringResource(R.string.goal_assessment_criteria_unassessed)
            } else {
                stringResource(
                    R.string.unit_result_speaking_criteria_heading,
                    criteria.count { it.evaluation == UnitResultEvaluation.PASSED }
                )
            }
        )
        criteria.forEach { criterion ->
            key(criterion.id) {
                UnitResultCriterionCard(
                    criterion = criterion,
                    title = stringResource(
                        when (criterion.criterion) {
                            AssessmentCriterionType.RANGE -> R.string.unit_result_criterion_range_title
                            AssessmentCriterionType.ACCURACY -> R.string.unit_result_criterion_accuracy_title
                            AssessmentCriterionType.FLUENCY -> R.string.unit_result_criterion_fluency_title
                            AssessmentCriterionType.INTERACTION -> R.string.unit_result_criterion_interaction_title
                            AssessmentCriterionType.COHERENCE -> R.string.unit_result_criterion_coherence_title
                        }
                    )
                )
            }
        }
    }
}

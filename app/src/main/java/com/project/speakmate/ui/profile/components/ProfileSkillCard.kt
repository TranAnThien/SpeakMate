package com.project.speakmate.ui.profile.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.components.assessment.AssessmentCriterionType
import com.project.speakmate.ui.components.assessment.AssessmentCriterionUiState
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun ProfileSkillCard(skill: AssessmentCriterionUiState, modifier: Modifier = Modifier) {
    val title =
        stringResource(
            when (skill.criterion) {
                AssessmentCriterionType.RANGE -> R.string.unit_result_criterion_range_title
                AssessmentCriterionType.ACCURACY -> R.string.unit_result_criterion_accuracy_title
                AssessmentCriterionType.FLUENCY -> R.string.unit_result_criterion_fluency_title
                AssessmentCriterionType.INTERACTION -> R.string.unit_result_criterion_interaction_title
                AssessmentCriterionType.COHERENCE -> R.string.unit_result_criterion_coherence_title
            }
        )
    val description =
        stringResource(
            when (skill.criterion) {
                AssessmentCriterionType.RANGE -> R.string.profile_criterion_range_description
                AssessmentCriterionType.ACCURACY -> R.string.profile_criterion_accuracy_description
                AssessmentCriterionType.FLUENCY -> R.string.profile_criterion_fluency_description
                AssessmentCriterionType.INTERACTION -> R.string.profile_criterion_interaction_description
                AssessmentCriterionType.COHERENCE -> R.string.profile_criterion_coherence_description
            }
        )
    val (chipLabel, chipBg, chipFg) =
        if (skill.isPassed) {
            Triple(
                stringResource(R.string.placement_passed),
                DesignColor.SuccessContainer,
                DesignColor.OnSuccessContainer
            )
        } else {
            Triple(
                stringResource(R.string.profile_criterion_not_met),
                DesignColor.ErrorSurface,
                DesignColor.OnErrorContainer
            )
        }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = DesignColor.Text
                )
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = DesignColor.Muted
                    )
                }
            }
            Surface(shape = CircleShape, color = chipBg) {
                Text(
                    text = chipLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = chipFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

package com.project.speakmate.ui.training.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.GoalAssessmentActionUiState

@Composable
fun GoalAssessmentRequiredActions(actions: List<GoalAssessmentActionUiState>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TitleText(text = stringResource(R.string.goal_assessment_required_actions_count, actions.size))
        actions.forEachIndexed { index, action ->
            key(index, action.id) {
                SpeakMateCard {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_training_assessment_requirement),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = DesignColor.Tertiary
                        )
                        DetailText(text = action.text, modifier = Modifier.weight(1f), color = DesignColor.Text)
                        CaptionText(
                            text = stringResource(R.string.goal_assessment_required),
                            modifier = Modifier
                                .background(DesignColor.TertiaryContainer, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            color = DesignColor.OnTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}

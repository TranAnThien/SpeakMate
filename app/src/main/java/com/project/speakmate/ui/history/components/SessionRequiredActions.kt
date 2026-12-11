package com.project.speakmate.ui.history.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.assessment.AssessmentActionRow
import com.project.speakmate.ui.components.assessment.AssessmentActionStatus
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.history.state.SessionActionUiState

@Composable
fun SessionRequiredActions(actions: List<SessionActionUiState>, modifier: Modifier = Modifier) {
    SpeakMateCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 16.dp,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TitleText(text = stringResource(R.string.unit_result_required_actions))
        actions.forEachIndexed { index, action ->
            key(index, action.id) {
                AssessmentActionRow(
                    text = action.text.ifBlank { stringResource(R.string.history_action_unavailable) },
                    status =
                        if (action.isCompleted) AssessmentActionStatus.PASSED else AssessmentActionStatus.NOT_PASSED,
                    statusLabel =
                        stringResource(
                            if (action.isCompleted) R.string.unit_result_action_completed
                            else R.string.unit_result_action_incomplete
                        )
                )
            }
        }
    }
}

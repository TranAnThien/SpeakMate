package com.project.speakmate.ui.history.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.history.state.SessionActionUiState
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun SessionRequiredActions(actions: List<SessionActionUiState>, modifier: Modifier = Modifier) {
    val completedCount = actions.count { it.isCompleted }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.unit_result_communication_heading, completedCount, actions.size),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = DesignColor.Text
        )
        actions.forEachIndexed { index, action ->
            key(index, action.id) {
                val icon = if (action.isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.Cancel
                val tint = if (action.isCompleted) DesignColor.OnSuccessContainer else DesignColor.OnErrorContainer
                val statusLabel =
                    stringResource(
                        if (action.isCompleted) R.string.unit_result_action_completed
                        else R.string.unit_result_action_incomplete
                    )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = DesignColor.Surface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = action.text.ifBlank { stringResource(R.string.history_action_unavailable) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = DesignColor.Text
                            )
                            Text(
                                text = statusLabel,
                                fontSize = 12.sp,
                                color = DesignColor.Muted
                            )
                        }
                    }
                }
            }
        }
    }
}

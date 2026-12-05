package com.project.speakmate.ui.training.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.TrainingActivityDestination
import com.project.speakmate.ui.training.state.TrainingGoalUiState
import com.project.speakmate.ui.training.state.TrainingProgressStatus

@Composable
fun TrainingGoalCard(
    goal: TrainingGoalUiState,
    onToggle: () -> Unit,
    onOpenGoal: () -> Unit,
    onOpenUnit: (TrainingActivityDestination) -> Unit,
    modifier: Modifier = Modifier,
    showDetailButton: Boolean = true,
    forceCollapsed: Boolean = false
) {
    val expansionDescription =
        stringResource(if (goal.isExpanded && !forceCollapsed) R.string.accessibility_expanded else R.string.accessibility_collapsed)
    val headerIcon =
        when (goal.status) {
            TrainingProgressStatus.COMPLETED -> Icons.Rounded.CheckCircle
            TrainingProgressStatus.CURRENT -> Icons.Outlined.Flag
            TrainingProgressStatus.LOCKED -> Icons.Outlined.Lock
        }
    val headerTint =
        when (goal.status) {
            TrainingProgressStatus.COMPLETED -> DesignColor.OnSuccessContainer
            TrainingProgressStatus.CURRENT -> DesignColor.Primary
            TrainingProgressStatus.LOCKED -> DesignColor.Muted
        }
    val titleColor = if (goal.status == TrainingProgressStatus.LOCKED) DesignColor.Muted else DesignColor.Text

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DesignColor.Surface
    ) {
        Column(modifier = Modifier.padding(bottom = 4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .semantics { stateDescription = expansionDescription }
                    .clickable(role = Role.Button, onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = headerIcon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = headerTint
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = goal.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = goal.summary,
                        fontSize = 12.sp,
                        color = DesignColor.Muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PathStatusChip(status = goal.status)
            }

            if (showDetailButton && goal.status != TrainingProgressStatus.LOCKED) {
                Box(
                    modifier = Modifier.padding(start = 52.dp, end = 16.dp, bottom = 12.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenGoal,
                        modifier = Modifier.height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DesignColor.SecondaryContainer,
                            contentColor = DesignColor.OnSecondaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.training_goal_details_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (goal.isExpanded && !forceCollapsed) {
                goal.units.forEach { unit ->
                    key(unit.isAssessment, unit.id) {
                        val onOpen =
                            remember(unit.destination, onOpenUnit) {
                                {
                                    unit.destination?.let(onOpenUnit)
                                    Unit
                                }
                            }
                        TrainingUnitRow(unit = unit, onOpen = onOpen)
                    }
                }
            }
        }
    }
}

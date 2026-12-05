package com.project.speakmate.ui.training.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.TrainingProgressStatus

@Composable
fun PathLevelBadge(
    level: String?,
    modifier: Modifier = Modifier
) {
    val isAssessed = !level.isNullOrBlank()
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (isAssessed) DesignColor.PrimaryContainer else DesignColor.SurfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.training_speaking_badge_prefix),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isAssessed) DesignColor.OnPrimaryContainer else DesignColor.Muted
            )
            Text(
                text = level ?: stringResource(R.string.training_speaking_badge_unassessed),
                fontSize = if (isAssessed) 16.sp else 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isAssessed) DesignColor.OnPrimaryContainer else DesignColor.Muted
            )
        }
    }
}

@Composable
fun PathStatusChip(
    status: TrainingProgressStatus,
    modifier: Modifier = Modifier,
    onCurrentWhiteBg: Boolean = false
) {
    val labelRes =
        when (status) {
            TrainingProgressStatus.COMPLETED -> R.string.training_status_passed
            TrainingProgressStatus.CURRENT -> R.string.training_status_current
            TrainingProgressStatus.LOCKED -> R.string.training_status_locked
        }
    val (bg, fg) =
        when (status) {
            TrainingProgressStatus.COMPLETED -> DesignColor.SuccessContainer to DesignColor.OnSuccessContainer
            TrainingProgressStatus.CURRENT ->
                (if (onCurrentWhiteBg) Color.White else DesignColor.SecondaryContainer) to
                    DesignColor.OnSecondaryContainer
            TrainingProgressStatus.LOCKED -> DesignColor.SurfaceContainerHigh to DesignColor.Muted
        }
    Surface(
        modifier = modifier.height(24.dp),
        shape = CircleShape,
        color = bg
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(labelRes),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = fg
            )
        }
    }
}

@Composable
fun PathFreePracticeCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface,
        border = BorderStroke(1.dp, DesignColor.Border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.training_free_practice_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = DesignColor.Text
            )
            Text(
                text = stringResource(R.string.training_unassessed_practice),
                style = MaterialTheme.typography.bodyMedium,
                color = DesignColor.Muted
            )
        }
    }
}

@Composable
fun PathCompletedSummaryCard(
    completedCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = DesignColor.Surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = DesignColor.OnSuccessContainer
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.training_goals_completed_summary_title, completedCount, totalCount),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DesignColor.Text
                )
                Text(
                    text = stringResource(R.string.training_goals_completed_summary_subtitle),
                    fontSize = 12.sp,
                    color = DesignColor.Muted
                )
            }
            PathStatusChip(status = TrainingProgressStatus.COMPLETED)
        }
    }
}

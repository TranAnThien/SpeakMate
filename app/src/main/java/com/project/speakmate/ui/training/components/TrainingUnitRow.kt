package com.project.speakmate.ui.training.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.TrainingProgressStatus
import com.project.speakmate.ui.training.state.TrainingUnitUiState

@Composable
fun TrainingUnitRow(
    unit: TrainingUnitUiState,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCurrent = unit.status == TrainingProgressStatus.CURRENT
    val bg = if (isCurrent) DesignColor.SecondaryContainer else DesignColor.Surface
    val icon =
        when (unit.status) {
            TrainingProgressStatus.COMPLETED -> Icons.Rounded.CheckCircle
            TrainingProgressStatus.CURRENT -> Icons.Rounded.PlayCircle
            TrainingProgressStatus.LOCKED -> Icons.Outlined.Lock
        }
    val iconTint =
        when (unit.status) {
            TrainingProgressStatus.COMPLETED -> DesignColor.OnSuccessContainer
            TrainingProgressStatus.CURRENT -> DesignColor.Primary
            TrainingProgressStatus.LOCKED -> DesignColor.Muted
        }
    val titleColor = if (unit.status == TrainingProgressStatus.LOCKED) DesignColor.Muted else DesignColor.Text
    val description =
        if (unit.description.isNotBlank()) unit.description
        else if (unit.isAssessment) stringResource(R.string.training_assessment_description)
        else ""

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = unit.destination != null, onClick = onOpen),
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = iconTint
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = unit.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        fontSize = 12.sp,
                        color = DesignColor.Muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            PathStatusChip(
                status = unit.status,
                onCurrentWhiteBg = isCurrent
            )
        }
    }
}

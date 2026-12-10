package com.project.speakmate.ui.history.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PracticeType
import com.project.speakmate.ui.history.historyResultText
import com.project.speakmate.ui.history.rememberHistoryPracticeTypeLabel
import com.project.speakmate.ui.history.rememberHistoryTime
import com.project.speakmate.ui.history.state.HistoryResultPresentation
import com.project.speakmate.ui.history.state.HistorySessionUiState
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun HistorySessionCard(session: HistorySessionUiState, onOpenSession: () -> Unit, modifier: Modifier = Modifier) {
    val time = rememberHistoryTime(session.startedAtMillis)
    val typeLabel = rememberHistoryPracticeTypeLabel(session.practiceType)
    val title =
        if (session.title.isNotBlank()) {
            stringResource(R.string.history_session_title_format, typeLabel, session.title)
        } else {
            stringResource(R.string.history_content_unavailable)
        }
    val metadata =
        listOf(time, session.duration)
            .filter(String::isNotBlank)
            .joinToString(" · ")
    val showOutcomeChip = session.result != HistoryResultPresentation.COMPLETED
    val resultLabel = if (showOutcomeChip) historyResultText(session.result) else ""
    val (chipBg, chipFg) = when (session.result) {
        HistoryResultPresentation.PASSED -> DesignColor.SuccessContainer to DesignColor.OnSuccessContainer
        HistoryResultPresentation.PARTIAL -> DesignColor.TertiaryContainer to DesignColor.OnTertiaryContainer
        HistoryResultPresentation.NOT_PASSED -> DesignColor.ErrorSurface to DesignColor.OnErrorContainer
        HistoryResultPresentation.NOT_EVALUATED -> DesignColor.SurfaceContainer to DesignColor.Text
        HistoryResultPresentation.COMPLETED -> Color.Transparent to Color.Transparent
    }
    val leadingIcon = when (session.practiceType) {
        PracticeType.FREE_PRACTICE -> Icons.Outlined.PlayCircle
        PracticeType.GOAL_ASSESSMENT -> Icons.Outlined.Flag
        PracticeType.TRAINING_UNIT -> Icons.Outlined.BookmarkAdded
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenSession),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface
    ) {
        if (LocalDensity.current.fontScale > 1.2f) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = DesignColor.Primary
                    )
                    HistorySessionDescription(title = title, metadata = metadata, modifier = Modifier.weight(1f))
                }
                if (showOutcomeChip) {
                    HistoryOutcomePill(label = resultLabel, bg = chipBg, fg = chipFg)
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = DesignColor.Primary
                )
                HistorySessionDescription(
                    title = title,
                    metadata = metadata,
                    modifier = Modifier.weight(1f)
                )
                if (showOutcomeChip) {
                    HistoryOutcomePill(label = resultLabel, bg = chipBg, fg = chipFg)
                }
            }
        }
    }
}

@Composable
private fun HistorySessionDescription(title: String, metadata: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = DesignColor.Text
        )
        Text(
            text = metadata,
            fontSize = 12.sp,
            color = DesignColor.Muted
        )
    }
}

@Composable
private fun HistoryOutcomePill(label: String, bg: Color, fg: Color) {
    Surface(shape = CircleShape, color = bg) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

package com.project.speakmate.ui.history.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PracticeCompletionStatus
import com.project.speakmate.domain.model.PracticeType
import com.project.speakmate.ui.components.assessment.practiceSaveFailureText
import com.project.speakmate.ui.history.rememberHistoryDate
import com.project.speakmate.ui.history.rememberHistoryPracticeTypeLabel
import com.project.speakmate.ui.history.rememberHistoryTime
import com.project.speakmate.ui.history.state.HistoryPendingSessionUiState
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun HistoryPendingSessionCard(
    session: HistoryPendingSessionUiState,
    onRetrySave: () -> Unit,
    onSaveUnassessed: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit = {}
) {
    val date = rememberHistoryDate(session.startedAtMillis)
    val time = rememberHistoryTime(session.startedAtMillis)
    val typeLabel = rememberHistoryPracticeTypeLabel(session.practiceType)
    val statusLabel =
        when (session.status) {
            PracticeCompletionStatus.GRADING -> stringResource(R.string.history_pending_grading)
            PracticeCompletionStatus.AWAITING_GRADING -> stringResource(R.string.assessment_pending_title)
            PracticeCompletionStatus.SAVING -> stringResource(R.string.session_detail_awaiting_confirmation_title)
            PracticeCompletionStatus.SAVE_FAILED ->
                if (session.canRetrySave) stringResource(R.string.session_detail_awaiting_confirmation_title)
                else practiceSaveFailureText(session.saveFailure)
        }
    val cardTitle =
        if (session.title.isNotBlank()) stringResource(R.string.history_session_title_format, typeLabel, session.title)
        else stringResource(R.string.history_recovery_title)
    val metadata =
        if (session.startedAtMillis == null) statusLabel
        else "$date · $time · $statusLabel"
    val previewLabel =
        if (session.title.isNotBlank()) stringResource(R.string.history_pending_preview_named, session.title)
        else stringResource(R.string.history_view_temporary)
    val leadingIcon = when (session.practiceType) {
        PracticeType.FREE_PRACTICE -> Icons.Outlined.PlayCircle
        PracticeType.GOAL_ASSESSMENT -> Icons.Outlined.Flag
        PracticeType.TRAINING_UNIT, null -> Icons.Outlined.BookmarkAdded
    }
    val canOpen =
        session.status == PracticeCompletionStatus.SAVING ||
            session.status == PracticeCompletionStatus.SAVE_FAILED ||
            session.status == PracticeCompletionStatus.AWAITING_GRADING

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .then(if (canOpen) Modifier.clickable(onClick = onOpen) else Modifier),
            shape = RoundedCornerShape(12.dp),
            color = DesignColor.Surface
        ) {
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = cardTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DesignColor.Text
                    )
                    Text(
                        text = metadata,
                        fontSize = 12.sp,
                        color =
                            if (session.status == PracticeCompletionStatus.SAVE_FAILED && !session.canRetrySave)
                                DesignColor.Error
                            else DesignColor.Muted
                    )
                }
                if (session.status == PracticeCompletionStatus.GRADING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = DesignColor.Primary
                    )
                }
            }
        }

        if (session.status == PracticeCompletionStatus.SAVING ||
            session.status == PracticeCompletionStatus.SAVE_FAILED
        ) {
            FilledTonalButton(
                onClick = onOpen,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = DesignColor.SecondaryContainer,
                    contentColor = DesignColor.OnSecondaryContainer
                )
            ) {
                if (session.status == PracticeCompletionStatus.SAVING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = DesignColor.OnSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(previewLabel, style = MaterialTheme.typography.labelLarge)
            }
        }

        if (session.status == PracticeCompletionStatus.AWAITING_GRADING ||
            (session.status == PracticeCompletionStatus.SAVE_FAILED && session.canRetrySave)
        ) {
            FilledTonalButton(
                onClick = onRetrySave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = DesignColor.SecondaryContainer,
                    contentColor = DesignColor.OnSecondaryContainer
                )
            ) {
                Text(
                    text =
                        stringResource(
                            if (session.status == PracticeCompletionStatus.AWAITING_GRADING)
                                R.string.assessment_retry_grading
                            else R.string.unit_result_retry_save
                        ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (session.status == PracticeCompletionStatus.AWAITING_GRADING) {
            FilledTonalButton(
                onClick = onSaveUnassessed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = DesignColor.SecondaryContainer,
                    contentColor = DesignColor.OnSecondaryContainer
                )
            ) {
                Text(
                    text = stringResource(R.string.assessment_save_unassessed),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (session.status == PracticeCompletionStatus.AWAITING_GRADING ||
            session.status == PracticeCompletionStatus.SAVE_FAILED
        ) {
            FilledTonalButton(
                onClick = onDiscard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = DesignColor.SecondaryContainer,
                    contentColor = DesignColor.OnSecondaryContainer
                )
            ) {
                Text(
                    text =
                        stringResource(
                            if (session.status == PracticeCompletionStatus.SAVE_FAILED)
                                R.string.session_detail_discard_pending
                            else R.string.history_recovery_discard
                        ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

package com.project.speakmate.ui.practice.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.practice.state.PracticeSummaryPresentation
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun PracticeSummaryFooter(
    presentation: PracticeSummaryPresentation,
    canRetrySave: Boolean,
    hasTranscript: Boolean,
    canReload: Boolean,
    onViewTranscript: () -> Unit,
    onGoHome: () -> Unit,
    onOpenHistory: () -> Unit,
    onRetrySave: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (presentation == PracticeSummaryPresentation.RESTORING) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when {
            presentation == PracticeSummaryPresentation.FINALIZING -> {
                PrimaryButton(text = stringResource(R.string.practice_summary_done), onClick = onGoHome)
            }
            presentation == PracticeSummaryPresentation.SAVED -> {
                PrimaryButton(text = stringResource(R.string.practice_summary_done), onClick = onGoHome)
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier =
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onViewTranscript)
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DetailText(
                            text = stringResource(R.string.practice_view_transcript),
                            style = DesignTypography.Button,
                            color = DesignColor.Primary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            presentation == PracticeSummaryPresentation.SAVE_FAILED -> {
                if (canRetrySave) {
                    PrimaryButton(text = stringResource(R.string.unit_result_retry_save), onClick = onRetrySave)
                    SecondaryButton(
                        text = stringResource(R.string.practice_summary_temporary_transcript),
                        onClick = onViewTranscript,
                        enabled = hasTranscript
                    )
                    SecondaryButton(text = stringResource(R.string.practice_summary_done), onClick = onGoHome)
                } else {
                    PrimaryButton(
                        text = stringResource(R.string.practice_summary_temporary_transcript),
                        onClick = onViewTranscript,
                        enabled = hasTranscript
                    )
                    SecondaryButton(text = stringResource(R.string.practice_summary_done), onClick = onGoHome)
                }
            }
            presentation == PracticeSummaryPresentation.SAVING -> {
                PrimaryButton(text = stringResource(R.string.practice_summary_done), onClick = onGoHome)
                SecondaryButton(
                    text = stringResource(R.string.practice_summary_temporary_transcript),
                    onClick = onViewTranscript,
                    enabled = hasTranscript
                )
            }
            presentation == PracticeSummaryPresentation.UNAVAILABLE -> {
                if (canReload) {
                    PrimaryButton(text = stringResource(R.string.content_reload), onClick = onRetry)
                    SecondaryButton(
                        text = stringResource(R.string.session_detail_return_history),
                        onClick = onOpenHistory
                    )
                } else {
                    PrimaryButton(
                        text = stringResource(R.string.session_detail_return_history),
                        onClick = onOpenHistory
                    )
                    SecondaryButton(
                        text = stringResource(R.string.practice_summary_return_catalog),
                        onClick = onGoHome
                    )
                }
            }
        }
    }
}

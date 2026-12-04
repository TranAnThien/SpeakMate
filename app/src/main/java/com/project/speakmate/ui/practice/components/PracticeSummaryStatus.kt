package com.project.speakmate.ui.practice.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.project.speakmate.R
import com.project.speakmate.domain.model.HistoryReadFailure
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.ui.components.assessment.practiceSaveFailureText
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.practice.state.PracticeSummaryPresentation
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.utils.AppConstant

@Composable
fun PracticeSummaryStatus(
    presentation: PracticeSummaryPresentation,
    saveFailure: PracticeSaveFailure?,
    hasTranscript: Boolean,
    loadFailure: HistoryReadFailure?,
    modifier: Modifier = Modifier
) {
    val isSaved = presentation == PracticeSummaryPresentation.SAVED
    val isFinalizing = presentation == PracticeSummaryPresentation.FINALIZING
    val isSaving = presentation == PracticeSummaryPresentation.SAVING
    val isRestoring = presentation == PracticeSummaryPresentation.RESTORING
    val isAccessDenied = presentation == PracticeSummaryPresentation.SAVE_FAILED &&
        saveFailure == PracticeSaveFailure.ACCESS_DENIED
    val description = when (presentation) {
        PracticeSummaryPresentation.SAVED -> stringResource(R.string.practice_summary_description)
        PracticeSummaryPresentation.FINALIZING -> stringResource(R.string.practice_summary_finalizing)
        PracticeSummaryPresentation.SAVING -> stringResource(
            if (hasTranscript) R.string.practice_summary_saving
            else R.string.practice_summary_saving_without_transcript
        )
        PracticeSummaryPresentation.SAVE_FAILED -> if (isAccessDenied) {
            stringResource(R.string.practice_summary_access_denied_description)
        } else practiceSaveFailureText(saveFailure)
        PracticeSummaryPresentation.UNAVAILABLE -> stringResource(
            when (loadFailure) {
                HistoryReadFailure.NETWORK -> R.string.practice_summary_restore_network_description
                HistoryReadFailure.NOT_FOUND -> R.string.practice_summary_restore_not_found_description
                HistoryReadFailure.ACCESS_DENIED -> R.string.practice_summary_restore_access_denied_description
                HistoryReadFailure.INVALID_DATA -> R.string.practice_summary_restore_invalid_description
                else -> R.string.practice_summary_unavailable
            }
        )
        PracticeSummaryPresentation.RESTORING -> stringResource(R.string.practice_summary_restoring)
    }
    StatusContent(
        title = if (isRestoring) "" else stringResource(
            when (presentation) {
                PracticeSummaryPresentation.FINALIZING -> R.string.practice_summary_finalizing_title
                PracticeSummaryPresentation.SAVE_FAILED -> R.string.practice_summary_save_failed_title
                PracticeSummaryPresentation.UNAVAILABLE -> when (loadFailure) {
                    HistoryReadFailure.NETWORK -> R.string.practice_summary_restore_network_title
                    HistoryReadFailure.NOT_FOUND -> R.string.practice_summary_restore_not_found_title
                    HistoryReadFailure.ACCESS_DENIED -> R.string.practice_summary_restore_access_denied_title
                    HistoryReadFailure.INVALID_DATA -> R.string.practice_summary_restore_invalid_title
                    else -> R.string.unit_result_unavailable
                }
                else -> R.string.practice_summary_title
            }
        ),
        description = description,
        modifier = modifier.fillMaxWidth(),
        titleStyle = DesignTypography.SectionTitle,
        descriptionStyle = if (isSaved || isRestoring) DesignTypography.Detail else DesignTypography.Body,
        descriptionColor = if (isSaved || isRestoring) DesignColor.Muted else DesignColor.Text,
        titleTextAlign = TextAlign.Center,
        descriptionTextAlign = TextAlign.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isSaved) 24.dp else if (isRestoring) 16.dp else 12.dp),
        illustration = {
            if (isRestoring) {
                SpeakMateLoadingIndicator(size = 48.dp)
            } else AnimatedMascot(
                animation = when (presentation) {
                    PracticeSummaryPresentation.SAVED -> MascotAnimation.RESULT_PASS
                    PracticeSummaryPresentation.FINALIZING -> MascotAnimation.ASSESSING
                    PracticeSummaryPresentation.SAVING -> MascotAnimation.CALL_MASCOT
                    else -> MascotAnimation.NETWORK_ERROR
                },
                modifier = Modifier.size(if (isSaved) 240.dp else 172.dp),
                iterations = if (isFinalizing || isSaving) LottieConstants.IterateForever else 1,
                marker = if (isSaving) AppConstant.CALL_MASCOT_IDLE_MARKER else null
            )
            if (isFinalizing || isSaving) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpeakMateLoadingIndicator(size = 16.dp, strokeWidth = 1.dp)
                    DetailText(
                        text = stringResource(
                            if (isFinalizing) R.string.practice_summary_finalizing_status
                            else R.string.practice_summary_saving_status
                        )
                    )
                }
            }
            if (isAccessDenied) PracticeSummaryAccessDeniedStatus()
        }
    )
}

@Composable
private fun PracticeSummaryAccessDeniedStatus(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(color = DesignColor.ErrorSurface, shape = CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_placement_failed),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = DesignColor.OnErrorContainer
        )
        CaptionText(
            text = stringResource(R.string.practice_summary_access_denied_status),
            style = DesignTypography.Badge,
            color = DesignColor.OnErrorContainer
        )
    }
}

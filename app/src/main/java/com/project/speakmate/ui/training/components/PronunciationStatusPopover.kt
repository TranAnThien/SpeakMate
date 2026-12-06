package com.project.speakmate.ui.training.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.project.speakmate.R
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

enum class PronunciationPopoverState {
    Idle,
    Preparing,
    Playing,
    Error
}

fun PronunciationState.toPopoverState(): PronunciationPopoverState =
    when (this) {
        PronunciationState.IDLE -> PronunciationPopoverState.Idle
        PronunciationState.LOADING -> PronunciationPopoverState.Preparing
        PronunciationState.PLAYING -> PronunciationPopoverState.Playing
        PronunciationState.FAILED -> PronunciationPopoverState.Error
    }

@Composable
fun PronunciationStatusCard(
    text: String,
    state: PronunciationPopoverState,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
    onRetryClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isError = state == PronunciationPopoverState.Error
    val statusLabel =
        stringResource(
            when (state) {
                PronunciationPopoverState.Idle -> R.string.pronunciation_status_idle
                PronunciationPopoverState.Preparing -> R.string.pronunciation_status_preparing
                PronunciationPopoverState.Playing -> R.string.pronunciation_status_playing
                PronunciationPopoverState.Error -> R.string.pronunciation_status_error
            }
        )

    Surface(
        modifier = modifier.width(296.dp),
        shape = RoundedCornerShape(16.dp),
        color = DesignColor.Surface,
        border =
            BorderStroke(
                width = 1.dp,
                color = if (isError) DesignColor.Error else DesignColor.Border
            ),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = statusLabel,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
                color = if (isError) DesignColor.Error else DesignColor.Primary
            )

            Text(
                text = text,
                style = DesignTypography.Body.copy(fontWeight = FontWeight.Medium),
                color = DesignColor.Text
            )

            when (state) {
                PronunciationPopoverState.Idle -> {
                    PopoverActionButton(
                        label = stringResource(R.string.pronunciation_action_listen),
                        color = DesignColor.Primary,
                        onClick = onPlayClick
                    )
                }
                PronunciationPopoverState.Preparing,
                PronunciationPopoverState.Playing -> {
                    PopoverActionButton(
                        label = stringResource(R.string.call_pronunciation_stop),
                        color = DesignColor.Primary,
                        onClick = onStopClick
                    )
                }
                PronunciationPopoverState.Error -> {
                    PopoverActionButton(
                        label = stringResource(R.string.content_retry),
                        color = DesignColor.Primary,
                        onClick = onRetryClick
                    )
                    PopoverActionButton(
                        label = stringResource(R.string.pronunciation_action_dismiss),
                        color = DesignColor.Muted,
                        onClick = onDismissClick
                    )
                }
            }
        }
    }
}

@Composable
private fun PopoverActionButton(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = CircleShape,
        colors = ButtonDefaults.textButtonColors(contentColor = color)
    ) {
        Text(
            text = label,
            style = DesignTypography.Badge
        )
    }
}

@Composable
fun PronunciationStatusPopup(
    text: String,
    state: PronunciationPopoverState,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
    onRetryClick: () -> Unit,
    onDismissClick: () -> Unit,
    alignment: Alignment = Alignment.TopEnd
) {
    Popup(
        alignment = alignment,
        onDismissRequest = onDismissClick,
        properties = PopupProperties(focusable = true)
    ) {
        PronunciationStatusCard(
            text = text,
            state = state,
            onPlayClick = onPlayClick,
            onStopClick = onStopClick,
            onRetryClick = onRetryClick,
            onDismissClick = onDismissClick
        )
    }
}

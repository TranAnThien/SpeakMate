package com.project.speakmate.ui.training.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PronunciationPlaybackState
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.utils.extension.default

@Composable
fun PreparationAudioStatusCaption(
    text: String,
    playback: PronunciationPlaybackState,
    modifier: Modifier = Modifier
) {
    if (text.isBlank() || playback.text != text) return
    val (labelRes, color) =
        when (playback.status) {
            PronunciationState.LOADING -> R.string.call_pronunciation_loading to DesignColor.Primary
            PronunciationState.PLAYING -> R.string.preparation_audio_playing_hint to DesignColor.Primary
            PronunciationState.FAILED -> R.string.preparation_audio_failed_hint to DesignColor.Error
            else -> return
        }
    CaptionText(text = stringResource(labelRes), color = color, modifier = modifier)
}

@Composable
fun PreparationAudioButton(
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "",
    playback: PronunciationPlaybackState = PronunciationPlaybackState(),
    showContainer: Boolean = true
) {
    val status = playback.status.takeIf { playback.text == text }.default(PronunciationState.IDLE)
    var showPopover by remember(text) { mutableStateOf(false) }

    LaunchedEffect(playback.text) {
        if (playback.text.isNotBlank() && playback.text != text) {
            showPopover = false
        }
    }

    val label =
        stringResource(
            when (status) {
                PronunciationState.LOADING -> R.string.call_pronunciation_loading
                PronunciationState.PLAYING -> R.string.call_pronunciation_stop
                PronunciationState.FAILED -> R.string.preparation_audio_retry
                else -> R.string.accessibility_play_audio
            }
        )
    val containerColor =
        when {
            !showContainer -> Color.Transparent
            status == PronunciationState.FAILED -> DesignColor.ErrorSurface
            else -> DesignColor.PrimaryContainer
        }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(containerColor)
                .semantics { contentDescription = label }
                .clickable(
                    enabled = text.isNotBlank(),
                    role = Role.Button,
                    onClick = {
                        showPopover = true
                        onPlay()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when (status) {
                PronunciationState.LOADING -> SpeakMateLoadingIndicator(size = 22.dp)
                PronunciationState.PLAYING ->
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        tint = DesignColor.Primary,
                        modifier = Modifier.size(22.dp)
                    )
                PronunciationState.FAILED ->
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = DesignColor.Error,
                        modifier = Modifier.size(22.dp)
                    )
                else ->
                    Image(
                        painter = painterResource(R.drawable.ic_training_preparation_speaker),
                        contentDescription = null,
                        colorFilter = if (showContainer) null else ColorFilter.tint(DesignColor.Text),
                        modifier = Modifier.size(22.dp)
                    )
            }
        }

        if (showPopover && text.isNotBlank()) {
            PronunciationStatusPopup(
                text = text,
                state = status.toPopoverState(),
                onPlayClick = onPlay,
                onStopClick = onPlay,
                onRetryClick = onPlay,
                onDismissClick = { showPopover = false }
            )
        }
    }
}

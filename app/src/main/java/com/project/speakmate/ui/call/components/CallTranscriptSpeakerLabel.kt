package com.project.speakmate.ui.call.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun CallTranscriptSpeakerLabel(
    isUser: Boolean,
    isPartial: Boolean,
    isInterrupted: Boolean,
    modifier: Modifier = Modifier
) {
    val speaker = stringResource(if (isUser) R.string.call_transcript_user else R.string.call_transcript_ai)
    CaptionText(
        text = when {
            isInterrupted -> stringResource(R.string.call_transcript_interrupted_speaker, speaker)
            isPartial -> stringResource(R.string.call_transcript_temporary_speaker, speaker)
            else -> speaker
        },
        modifier = modifier,
        style = DesignTypography.Badge,
        color = if (isUser) DesignColor.OnPrimaryContainer else DesignColor.Muted
    )
}

package com.project.speakmate.ui.history.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.SenderType
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiState
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun SessionTranscriptMessage(message: TranscriptMessageUiState, modifier: Modifier = Modifier) {
    val bg = if (message.isUser) DesignColor.PrimaryContainer else DesignColor.SurfaceContainer
    val speakerColor = if (message.isUser) DesignColor.OnPrimaryContainer else DesignColor.Muted
    val bodyColor = if (message.isUser) DesignColor.OnPrimaryContainer else DesignColor.Text
    val speakerLabel =
        when {
            message.sender == null -> ""
            message.sender == SenderType.USER -> stringResource(R.string.session_speaker_user)
            message.isInterrupted -> stringResource(R.string.session_speaker_ai_interrupted)
            else -> stringResource(R.string.session_speaker_ai)
        }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 300.dp),
            shape = RoundedCornerShape(16.dp),
            color = bg
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (speakerLabel.isNotBlank()) {
                    Text(
                        text = speakerLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = speakerColor
                    )
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge.copy(color = bodyColor)
                )
            }
        }
    }
}

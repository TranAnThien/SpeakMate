package com.project.speakmate.ui.call.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.call.state.CallTranscriptMessageUiState
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun CallTranscriptPeekBar(
    latestMessage: CallTranscriptMessageUiState?,
    onOpenTranscript: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true
) {
    val previewText =
        when {
            latestMessage == null -> stringResource(R.string.call_transcript_peek_empty)
            latestMessage.isUser -> stringResource(R.string.call_transcript_peek_user, latestMessage.text)
            latestMessage.isInterrupted ->
                stringResource(R.string.call_transcript_peek_ai_interrupted, latestMessage.text)
            else -> stringResource(R.string.call_transcript_peek_ai, latestMessage.text)
        }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = DesignColor.SurfaceContainerLow,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .clickable(
                        enabled = isEnabled,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.call_transcript),
                        onClick = onOpenTranscript
                    )
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(width = 32.dp, height = 4.dp).background(DesignColor.Muted, CircleShape))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DetailText(
                    text = previewText,
                    modifier = Modifier.weight(1f),
                    color = DesignColor.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    painter = painterResource(R.drawable.ic_call_expand_less),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = DesignColor.Text
                )
            }
        }
    }
}

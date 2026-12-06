package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.domain.model.PronunciationPlaybackState
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.PreparationPatternUiState

@Composable
fun PreparationPatternCard(
    pattern: PreparationPatternUiState,
    onPlayPattern: () -> Unit,
    onPlayExample: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    playback: PronunciationPlaybackState = PronunciationPlaybackState(),
    index: Int? = null
) {
    val firstExample = pattern.examples.firstOrNull()
    val isPlaybackActive =
        playback.text == pattern.pattern && playback.status != PronunciationState.IDLE

    SpeakMateCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 16.dp,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TitleText(text = pattern.pattern)
                if (index != null) {
                    DetailText(text = "Mẫu ${index + 1}", color = DesignColor.Muted)
                }
            }
            PreparationAudioButton(
                onPlay = onPlayPattern,
                text = pattern.pattern,
                playback = playback,
                showContainer = false
            )
        }
        DetailText(text = pattern.meaning, color = DesignColor.Text)
        if (firstExample != null && firstExample.sentence.isNotBlank()) {
            Text(
                text = firstExample.sentence,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = DesignColor.Muted
            )
        }
        if (isPlaybackActive) {
            PreparationAudioStatusCaption(text = pattern.pattern, playback = playback)
        } else if (pattern.usage.isNotBlank()) {
            Text(
                text = pattern.usage,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = DesignColor.Primary
            )
        }
    }
}

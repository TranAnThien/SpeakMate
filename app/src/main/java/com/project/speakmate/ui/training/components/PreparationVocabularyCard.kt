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
import com.project.speakmate.ui.training.state.PreparationVocabularyUiState

@Composable
fun PreparationVocabularyCard(
    word: PreparationVocabularyUiState,
    onPlayWord: () -> Unit,
    onPlayExample: () -> Unit = {},
    modifier: Modifier = Modifier,
    playback: PronunciationPlaybackState = PronunciationPlaybackState()
) {
    val isWordPlaybackActive =
        playback.text == word.word && playback.status != PronunciationState.IDLE
    SpeakMateCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 16.dp,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TitleText(text = word.word)
                if (word.pronunciationLabel.isNotBlank()) {
                    DetailText(text = word.pronunciationLabel, color = DesignColor.Muted)
                }
            }
            PreparationAudioButton(
                onPlay = onPlayWord,
                text = word.word,
                playback = playback,
                showContainer = false
            )
        }
        DetailText(text = word.meaning, color = DesignColor.Text)
        if (word.example.sentence.isNotBlank()) {
            Text(
                text = word.example.sentence,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = DesignColor.Muted
            )
        }
        if (isWordPlaybackActive) {
            PreparationAudioStatusCaption(text = word.word, playback = playback)
        } else if (word.example.translation.isNotBlank()) {
            Text(
                text = word.example.translation,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = DesignColor.Primary
            )
        }
    }
}

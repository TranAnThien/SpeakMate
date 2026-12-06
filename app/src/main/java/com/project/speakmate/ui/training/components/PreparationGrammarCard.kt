package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.project.speakmate.ui.training.state.PreparationGrammarUiState

@Composable
fun PreparationGrammarCard(
    grammar: PreparationGrammarUiState,
    onPlayExample: (String) -> Unit,
    modifier: Modifier = Modifier,
    playback: PronunciationPlaybackState = PronunciationPlaybackState(),
    index: Int? = null
) {
    val firstExample = grammar.examples.firstOrNull()
    val exampleSentence = firstExample?.sentence.orEmpty()
    val onPlayFirst = remember(exampleSentence, onPlayExample) { { onPlayExample(exampleSentence) } }
    val subtitle =
        buildString {
            if (index != null) append("Cấu trúc ${index + 1}")
            if (grammar.structure.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(grammar.structure)
            }
        }
    val isPlaybackActive =
        exampleSentence.isNotBlank() &&
            playback.text == exampleSentence &&
            playback.status != PronunciationState.IDLE

    SpeakMateCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 16.dp,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TitleText(text = grammar.title)
                if (subtitle.isNotBlank()) {
                    DetailText(text = subtitle, color = DesignColor.Muted)
                }
            }
            if (exampleSentence.isNotBlank()) {
                PreparationAudioButton(
                    onPlay = onPlayFirst,
                    text = exampleSentence,
                    playback = playback,
                    showContainer = false
                )
            }
        }
        DetailText(text = grammar.explanation, color = DesignColor.Text)
        if (exampleSentence.isNotBlank()) {
            Text(
                text = exampleSentence,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = DesignColor.Muted
            )
        }
        if (isPlaybackActive) {
            PreparationAudioStatusCaption(text = exampleSentence, playback = playback)
        } else {
            val footer =
                buildString {
                    if (grammar.structure.isNotBlank()) {
                        append("Cấu trúc: ${grammar.structure}")
                        if (exampleSentence.isNotBlank()) append(" · ")
                    }
                    if (exampleSentence.isNotBlank()) append("Chạm loa để nghe ví dụ")
                }
            if (footer.isNotBlank()) {
                Text(
                    text = footer,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = DesignColor.Primary
                )
            }
        }
    }
}

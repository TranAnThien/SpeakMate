package com.project.speakmate.ui.call.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.ui.call.state.CallDictionaryStatus
import com.project.speakmate.ui.call.state.CallDictionaryUiState
import com.project.speakmate.ui.call.state.CallVocabularySaveStatus
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun CallDictionaryPopup(
    state: CallDictionaryUiState,
    onClose: () -> Unit,
    onPlayPronunciation: () -> Unit,
    onSaveWord: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onStopPronunciation: () -> Unit = {},
    hasNewMessages: Boolean = false,
    onJumpToLatest: () -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (state.pronunciation == PronunciationState.LOADING || state.pronunciation == PronunciationState.PLAYING) {
            PronunciationPillBanner(
                word = state.word,
                isPreparing = state.pronunciation == PronunciationState.LOADING,
                onStopPronunciation = onStopPronunciation
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            color = DesignColor.Surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, DesignColor.Border),
            shadowElevation = 4.dp
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CallDictionaryHeader(
                    state = state,
                    onClose = onClose,
                    onPlayPronunciation = onPlayPronunciation,
                    onStopPronunciation = onStopPronunciation
                )

                if (state.pronunciation == PronunciationState.FAILED) {
                    CaptionText(
                        text = stringResource(R.string.call_pronunciation_unavailable),
                        color = DesignColor.Error
                    )
                }

                when (state.status) {
                    CallDictionaryStatus.LOADING -> {
                        val loadingText =
                            if (state.sentence.isNotBlank()) {
                                stringResource(R.string.call_dictionary_loading_context, state.word, state.sentence)
                            } else {
                                stringResource(R.string.call_dictionary_loading)
                            }
                        Text(
                            text = loadingText,
                            style = MaterialTheme.typography.bodyMedium.copy(color = DesignColor.Text)
                        )
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                            color = DesignColor.Primary,
                            trackColor = DesignColor.SurfaceContainerHighest
                        )
                    }
                    CallDictionaryStatus.NOT_FOUND ->
                        CallDictionaryMessage(stringResource(R.string.call_dictionary_not_found))
                    CallDictionaryStatus.ERROR -> {
                        CallDictionaryMessage(stringResource(R.string.call_dictionary_error))
                        SecondaryButton(stringResource(R.string.call_dictionary_retry), onRetry)
                    }
                    CallDictionaryStatus.SUCCESS -> CallDictionaryContent(state, onSaveWord)
                }
            }
        }

        if (hasNewMessages) {
            OutlinedButton(
                onClick = onJumpToLatest,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = CircleShape,
                border = BorderStroke(1.dp, DesignColor.Outline),
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        containerColor = DesignColor.Surface,
                        contentColor = DesignColor.Primary
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.call_transcript_new_messages),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun CallDictionaryHeader(
    state: CallDictionaryUiState,
    onClose: () -> Unit,
    onPlayPronunciation: () -> Unit,
    onStopPronunciation: () -> Unit
) {
    val phoneticLine =
        listOf(state.phonetic, state.partOfSpeech)
            .filter { it.isNotBlank() }
            .joinToString(stringResource(R.string.call_dictionary_detail_separator))
    val playLabel = stringResource(R.string.call_dictionary_play_pronunciation)
    val stopLabel = stringResource(R.string.call_pronunciation_stop)
    val closeLabel = stringResource(R.string.call_dictionary_close)
    val showPronounceButton =
        state.status == CallDictionaryStatus.SUCCESS &&
            state.saveStatus != CallVocabularySaveStatus.LIMIT_EXCEEDED

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = state.word,
                style = MaterialTheme.typography.titleLarge,
                color = DesignColor.Text
            )
            if (state.status == CallDictionaryStatus.SUCCESS && phoneticLine.isNotEmpty()) {
                Text(
                    text = phoneticLine,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = DesignColor.Muted
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showPronounceButton) {
                val isPronouncing =
                    state.pronunciation == PronunciationState.LOADING ||
                        state.pronunciation == PronunciationState.PLAYING
                FilledTonalIconButton(
                    onClick = if (isPronouncing) onStopPronunciation else onPlayPronunciation,
                    enabled = state.pronunciation != PronunciationState.LOADING,
                    modifier = Modifier.size(48.dp),
                    colors =
                        IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = DesignColor.SecondaryContainer,
                            contentColor = DesignColor.OnSecondaryContainer
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isPronouncing) stopLabel else playLabel
                    )
                }
            }

            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = closeLabel,
                    tint = DesignColor.Muted
                )
            }
        }
    }
}

@Composable
private fun CallDictionaryContent(state: CallDictionaryUiState, onSaveWord: () -> Unit) {
    Text(
        text = state.meaning,
        style = MaterialTheme.typography.bodyMedium.copy(color = DesignColor.Text)
    )
    if (state.exampleSentence.isNotBlank()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = DesignColor.SurfaceContainerLow
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = state.exampleSentence,
                    style = MaterialTheme.typography.bodyMedium.copy(color = DesignColor.Text)
                )
                if (state.exampleTranslation.isNotBlank()) {
                    Text(
                        text = state.exampleTranslation,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = DesignColor.Muted
                    )
                }
            }
        }
    }
    if (state.saveStatus == CallVocabularySaveStatus.LIMIT_EXCEEDED) {
        CaptionText(
            text = stringResource(R.string.call_dictionary_save_limit_exceeded),
            color = DesignColor.Error
        )
        return
    }
    if (!state.canSave) {
        CallDictionaryMessage(stringResource(R.string.call_dictionary_insufficient))
        return
    }
    SaveWordTonalButton(saveStatus = state.saveStatus, onClick = onSaveWord)
    when (state.saveStatus) {
        CallVocabularySaveStatus.MOVED_TO_TOP ->
            CaptionText(text = stringResource(R.string.call_dictionary_moved_to_top))
        CallVocabularySaveStatus.SAVED_REPLACING_OLDEST ->
            CaptionText(text = stringResource(R.string.call_dictionary_oldest_removed))
        CallVocabularySaveStatus.FAILED ->
            CaptionText(
                text = stringResource(R.string.call_dictionary_save_failed),
                color = DesignColor.Error
            )
        else -> Unit
    }
}

@Composable
private fun SaveWordTonalButton(
    saveStatus: CallVocabularySaveStatus,
    onClick: () -> Unit
) {
    val isSaved =
        saveStatus == CallVocabularySaveStatus.SAVED ||
            saveStatus == CallVocabularySaveStatus.MOVED_TO_TOP ||
            saveStatus == CallVocabularySaveStatus.SAVED_REPLACING_OLDEST
    val enabled = saveStatus == CallVocabularySaveStatus.IDLE || saveStatus == CallVocabularySaveStatus.FAILED

    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(48.dp),
        shape = CircleShape,
        colors =
            ButtonDefaults.filledTonalButtonColors(
                containerColor = DesignColor.SecondaryContainer,
                contentColor = DesignColor.OnSecondaryContainer,
                disabledContainerColor = DesignColor.SecondaryContainer,
                disabledContentColor = DesignColor.OnSecondaryContainer
            ),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        when {
            saveStatus == CallVocabularySaveStatus.SAVING -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = DesignColor.OnSecondaryContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.call_dictionary_saving),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            isSaved -> {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.call_dictionary_saved),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            else -> {
                Text(
                    text = stringResource(R.string.call_dictionary_save),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun PronunciationPillBanner(
    word: String,
    isPreparing: Boolean,
    onStopPronunciation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label =
        if (isPreparing) stringResource(R.string.call_pronunciation_loading_word, word)
        else stringResource(R.string.call_pronunciation_playing_word, word)
    val stopDescription = stringResource(R.string.call_pronunciation_stop)

    Surface(
        onClick = onStopPronunciation,
        enabled = !isPreparing,
        modifier =
            modifier
                .height(48.dp)
                .semantics {
                    if (!isPreparing) {
                        role = Role.Button
                        contentDescription = stopDescription
                    }
                },
        shape = RoundedCornerShape(24.dp),
        color = DesignColor.SecondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPreparing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = DesignColor.OnSecondaryContainer
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = DesignColor.OnSecondaryContainer
                )
            }
            Text(
                text = label,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Medium,
                color = DesignColor.OnSecondaryContainer
            )
        }
    }
}

@Composable
private fun CallDictionaryMessage(text: String) {
    DetailText(text = text)
}

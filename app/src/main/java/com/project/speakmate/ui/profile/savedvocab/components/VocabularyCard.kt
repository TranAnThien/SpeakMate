package com.project.speakmate.ui.profile.savedvocab.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.domain.model.VocabularyItem
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun VocabularyCard(
    item: VocabularyItem,
    onPlayClick: (VocabularyItem) -> Unit,
    onDeleteClick: (VocabularyItem) -> Unit,
    modifier: Modifier = Modifier,
    playbackStatus: PronunciationState = PronunciationState.IDLE,
    onStopClick: () -> Unit = { onPlayClick(item) },
    deleteEnabled: Boolean = true
) {
    val play = remember(item, onPlayClick) { { onPlayClick(item) } }
    val delete = remember(item, onDeleteClick) { { onDeleteClick(item) } }
    val loadingDescription = stringResource(R.string.accessibility_loading)
    val detail =
        listOf(item.phonetic, item.partOfSpeech)
            .filter(String::isNotBlank)
            .joinToString(stringResource(R.string.saved_vocab_detail_separator))

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DesignColor.Surface
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.word,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DesignColor.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (detail.isNotBlank()) {
                        Text(
                            text = detail,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = DesignColor.Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (playbackStatus != PronunciationState.IDLE) {
                    InlineAudioStatusPill(
                        status = playbackStatus,
                        modifier =
                            Modifier.semantics {
                                if (playbackStatus == PronunciationState.LOADING) {
                                    stateDescription = loadingDescription
                                }
                            }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (playbackStatus) {
                        PronunciationState.LOADING,
                        PronunciationState.PLAYING -> {
                            InlineAudioActionButton(
                                label = stringResource(R.string.saved_vocab_stop),
                                onClick = onStopClick
                            )
                        }

                        PronunciationState.FAILED -> {
                            InlineAudioActionButton(
                                label = stringResource(R.string.content_retry),
                                onClick = play
                            )
                        }

                        PronunciationState.IDLE -> {
                            IconButton(onClick = play) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = stringResource(R.string.accessibility_play_pronunciation),
                                    tint = DesignColor.Muted
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (playbackStatus != PronunciationState.IDLE) {
                                onStopClick()
                            }
                            delete()
                        },
                        enabled = deleteEnabled
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.accessibility_delete_vocabulary),
                            tint = DesignColor.Muted
                        )
                    }
                }
            }

            Text(
                text = item.mean,
                modifier = Modifier.padding(end = 8.dp),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = DesignColor.Text
            )

            if (item.example.sentence.isNotBlank()) {
                Column(
                    modifier = Modifier.padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.example.sentence,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = DesignColor.Muted
                    )
                    if (item.example.translate.isNotBlank()) {
                        Text(
                            text = item.example.translate,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = DesignColor.Muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineAudioStatusPill(
    status: PronunciationState,
    modifier: Modifier = Modifier
) {
    val label =
        when (status) {
            PronunciationState.LOADING -> stringResource(R.string.saved_vocab_audio_preparing)
            PronunciationState.PLAYING -> stringResource(R.string.saved_vocab_audio_playing)
            PronunciationState.FAILED -> stringResource(R.string.saved_vocab_audio_error)
            PronunciationState.IDLE -> return
        }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = DesignColor.PrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            when (status) {
                PronunciationState.LOADING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = DesignColor.OnPrimaryContainer
                    )
                }

                PronunciationState.PLAYING -> {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = DesignColor.OnPrimaryContainer
                    )
                }

                PronunciationState.FAILED -> {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = DesignColor.OnPrimaryContainer
                    )
                }

                PronunciationState.IDLE -> Unit
            }

            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.Medium,
                color = DesignColor.OnPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InlineAudioActionButton(
    label: String,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier.defaultMinSize(minWidth = 58.dp, minHeight = 48.dp),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            color = DesignColor.Primary
        )
    }
}

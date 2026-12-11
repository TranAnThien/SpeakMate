package com.project.speakmate.ui.call.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.call.state.CallDictionaryUiState
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiState
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.utils.extension.defaultEmpty

@Composable
fun CallTranscriptContent(
    messages: List<TranscriptMessageUiState>,
    dictionary: CallDictionaryUiState?,
    listState: LazyListState,
    hasNewMessages: Boolean,
    hasReachedTranscriptLimit: Boolean,
    hintWord: String?,
    onClose: () -> Unit,
    onSelectWord: (String, Int, String, Rect) -> Unit,
    onSelectionBoundsChanged: (String, Int, Rect) -> Unit,
    onShowWordHint: (String) -> Unit,
    onGoToLatest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasOnlyTemporaryMessages = remember(messages) { messages.isNotEmpty() && messages.all { it.isPartial } }
    Column(modifier = modifier) {
        CallTranscriptHeader(onClose = onClose)
        if (messages.isEmpty()) {
            CallTranscriptEmptyContent(onClose = onClose, modifier = Modifier.weight(1f).fillMaxWidth())
        } else {
            CaptionText(
                text = stringResource(
                    when {
                        hasReachedTranscriptLimit -> R.string.call_transcript_limit_notice
                        hasOnlyTemporaryMessages -> R.string.call_transcript_temporary_notice
                        hintWord == "" -> R.string.call_transcript_punctuation_hint
                        hintWord != null -> R.string.call_transcript_word_hint
                        else -> R.string.call_transcript_hint
                    },
                    hintWord.defaultEmpty()
                ),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = messages, key = { it.id }, contentType = { it.isUser }) { message ->
                        CallTranscriptMessage(
                            message = message,
                            dictionary = dictionary?.takeIf { it.messageId == message.id },
                            onSelectWord = onSelectWord,
                            onSelectionBoundsChanged = onSelectionBoundsChanged,
                            onShowWordHint = onShowWordHint
                        )
                    }
                }
                if (hasNewMessages) {
                    PrimaryButton(
                        text = stringResource(R.string.call_transcript_new_messages),
                        onClick = onGoToLatest,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .width(IntrinsicSize.Max)
                            .shadow(elevation = 4.dp, shape = CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun CallTranscriptHeader(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(width = 32.dp, height = 4.dp).background(DesignColor.Muted, CircleShape))
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TitleText(
                text = stringResource(R.string.call_transcript_title),
                modifier = Modifier.weight(1f),
                style = DesignTypography.AppBar,
                color = DesignColor.Text
            )
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.ic_call_close),
                    contentDescription = stringResource(R.string.call_transcript_close),
                    tint = DesignColor.Text
                )
            }
        }
    }
}

@Composable
private fun CallTranscriptEmptyContent(onClose: () -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            StatusContent(
                title = stringResource(R.string.call_transcript_empty_title),
                description = stringResource(R.string.call_transcript_empty),
                modifier = Modifier.fillMaxWidth(),
                illustration = {
                    AnimatedMascot(animation = MascotAnimation.EMPTY_STATE, modifier = Modifier.size(160.dp))
                    CaptionText(
                        text = stringResource(R.string.call_transcript_empty_status),
                        color = DesignColor.Primary
                    )
                },
                actions = {
                    PrimaryButton(text = stringResource(R.string.call_transcript_close), onClick = onClose)
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                titleStyle = DesignTypography.SectionTitle,
                titleTextAlign = TextAlign.Center,
                descriptionTextAlign = TextAlign.Center,
                descriptionColor = DesignColor.Text
            )
        }
    }
}

package com.project.speakmate.ui.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.SenderType
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.card.HighlightTextCard
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.text.BodyText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.practice.components.PracticeSummaryFooter
import com.project.speakmate.ui.practice.components.PracticeSummaryStatus
import com.project.speakmate.ui.practice.components.parseMarkdownBold
import com.project.speakmate.ui.practice.state.PracticeSummaryPresentation
import com.project.speakmate.ui.practice.state.PracticeSummaryUiState
import com.project.speakmate.ui.theme.DesignColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeSummaryScreen(
    state: PracticeSummaryUiState,
    onBack: () -> Unit,
    onViewTranscript: () -> Unit,
    onGoHome: () -> Unit,
    onOpenHistory: () -> Unit,
    onRetrySave: () -> Unit,
    onCloseTranscript: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSaved = state.presentation == PracticeSummaryPresentation.SAVED
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
    ) {
        BackAppBar(title = stringResource(R.string.practice_summary_header), onBack = onBack)
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PracticeSummaryStatus(
                    presentation = state.presentation,
                    saveFailure = state.saveFailure,
                    hasTranscript = state.messages.isNotEmpty(),
                    loadFailure = state.loadFailure
                )
                if (state.scenarioTitle.isNotBlank() &&
                    state.presentation != PracticeSummaryPresentation.FINALIZING &&
                    state.presentation != PracticeSummaryPresentation.RESTORING &&
                    state.presentation != PracticeSummaryPresentation.UNAVAILABLE) {
                    SpeakMateCard(
                        backgroundColor = DesignColor.SurfaceContainer,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BodyText(text = state.scenarioTitle)
                        DetailText(
                            text = if (state.messages.isEmpty()) state.sessionDescription else stringResource(
                                R.string.practice_summary_session_details,
                                state.sessionDescription,
                                state.messages.size,
                                stringResource(
                                    if (isSaved) R.string.practice_summary_saved_status
                                    else R.string.practice_summary_unsaved_status
                                )
                            )
                        )
                    }
                }
            }
        }
        PracticeSummaryFooter(
            presentation = state.presentation,
            canRetrySave = state.canRetrySave,
            hasTranscript = state.messages.isNotEmpty(),
            canReload = state.canReload,
            onViewTranscript = onViewTranscript,
            onGoHome = onGoHome,
            onOpenHistory = onOpenHistory,
            onRetrySave = onRetrySave,
            onRetry = onRetry
        )
    }
    if (state.isTranscriptVisible) {
        ModalBottomSheet(onDismissRequest = onCloseTranscript) {
            TitleText(
                text =
                    stringResource(
                        if (isSaved) R.string.practice_summary_saved_status
                        else R.string.practice_summary_temporary_notice
                    ),
                modifier = Modifier.padding(24.dp),
                color = DesignColor.Primary
            )
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = state.messages, key = { it.id }, contentType = { it.sender }) { message ->
                    val formattedText = remember(message.text) { message.text.parseMarkdownBold() }
                    HighlightTextCard(
                        title =
                            stringResource(
                                if (message.sender == SenderType.USER) R.string.call_transcript_user
                                else R.string.call_transcript_ai
                            ),
                        text = formattedText,
                        backgroundColor = DesignColor.SecondaryButton,
                        textColor = DesignColor.Primary
                    )
                }
            }
            SecondaryButton(
                text = stringResource(R.string.practice_summary_close_transcript),
                onClick = onCloseTranscript,
                modifier = Modifier.padding(24.dp)
            )
        }
    }
}

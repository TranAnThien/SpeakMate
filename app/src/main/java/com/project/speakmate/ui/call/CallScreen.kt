package com.project.speakmate.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.domain.model.PlacementRole
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.call.components.CallAvatar
import com.project.speakmate.ui.call.components.CallControls
import com.project.speakmate.ui.call.components.CallEndConfirmation
import com.project.speakmate.ui.call.components.CallFailureContent
import com.project.speakmate.ui.call.components.CallFinalizingContent
import com.project.speakmate.ui.call.components.CallMicrophoneBlockedContent
import com.project.speakmate.ui.call.components.CallMicrophoneFailureContent
import com.project.speakmate.ui.call.components.CallPausedContent
import com.project.speakmate.ui.call.components.CallStatusHeader
import com.project.speakmate.ui.call.components.CallTranscriptPeekBar
import com.project.speakmate.ui.call.components.CallTranscriptSheet
import com.project.speakmate.ui.call.state.CallDialog
import com.project.speakmate.ui.call.state.CallPresentation
import com.project.speakmate.ui.call.state.CallUiState
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.dialog.MessageDialog
import com.project.speakmate.ui.components.text.BodyText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun CallScreen(
    state: CallUiState,
    onReturnToPreparation: () -> Unit,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
    onConfirmEndCall: () -> Unit,
    onContinueCall: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    onOpenTranscript: () -> Unit,
    onCloseTranscript: () -> Unit,
    onSelectTranscriptWord: (String, Int, String) -> Unit,
    onCloseDictionary: () -> Unit,
    onPlayDictionaryWord: () -> Unit,
    onSaveDictionaryWord: () -> Unit,
    modifier: Modifier = Modifier,
    transcriptListState: LazyListState = rememberLazyListState(),
    onResumeCall: () -> Unit = {},
    onRetryDictionary: () -> Unit = {},
    initialDictionaryAnchorTop: Dp = 0.dp,
    durationContent: @Composable () -> Unit = {},
    audioMeter: @Composable (Modifier) -> Unit = {},
    onShowTitle: () -> Unit = {},
    onHideTitle: () -> Unit = {},
    onStopDictionaryWord: () -> Unit = {},
    title: String = "",
    activityIndex: Int? = state.activityIndex,
    activityLevel: SpeakingLevel? = null,
    activityRole: PlacementRole? = null,
    goalNumber: Int? = state.goalNumber,
    goalTitle: String = state.goalTitle,
    isReplay: Boolean = state.isReplay,
    onOpenMicrophoneSettings: () -> Unit = {},
    onShowTranscriptWordHint: (String) -> Unit = {},
    shouldSavePractice: Boolean = true
) {
    BoxWithConstraints(modifier.fillMaxSize().background(DesignColor.RoutingBackground)) {
        if (state.presentation == CallPresentation.FAILED &&
            state.failure == CallFailure.MICROPHONE_PERMISSION &&
            !state.hasCompletionError) {
            CallMicrophoneFailureContent(
                title = title,
                hasRecoveryExpired = state.hasMicrophoneRecoveryExpired,
                onRetry = onRetry,
                onExit = onExit
            )
        } else if (state.presentation == CallPresentation.FAILED) {
            CallFailureContent(
                screenTitle = title,
                failure = state.failure,
                hasCallStarted = state.hasCallStarted,
                hasCompletionError = state.hasCompletionError,
                onRetry = onRetry,
                onExit = onExit,
                isUnitReplay = state.activityType == CallActivityType.TRAINING_UNIT && isReplay,
                activityIndex = activityIndex,
                goalNumber = goalNumber
            )
        } else if (state.presentation == CallPresentation.FINALIZING) {
            CallFinalizingContent(hasInterimOnlySpeech = state.hasInterimOnlySpeech)
        } else if (state.presentation == CallPresentation.MICROPHONE_BLOCKED) {
            CallMicrophoneBlockedContent(
                title = title,
                hasRecoveryFailed = state.hasMicrophoneRecoveryFailed,
                isResuming = state.isResuming,
                onOpenSettings = onOpenMicrophoneSettings,
                onRetry = onResumeCall,
                onEndCall = onEndCall
            )
        } else if (state.presentation == CallPresentation.PAUSED && !state.isTranscriptVisible) {
            CallPausedContent(
                screenTitle = title,
                isResuming = state.isResuming,
                hasNetworkRecovered = state.hasNetworkRecoveredWhilePaused,
                isTranscriptAvailable = state.isTranscriptAvailable,
                onResumeCall = onResumeCall,
                onOpenTranscript = onOpenTranscript,
                onEndCall = onEndCall
            )
        } else {
            val isConnecting = state.presentation == CallPresentation.CONNECTING
            val isReconnecting = state.presentation == CallPresentation.RECONNECTING
            val isPaused = state.presentation == CallPresentation.PAUSED
            val isReady = state.presentation == CallPresentation.READY
            val headerHeight = maxHeight * if (state.isTranscriptVisible) 0.4f else 0.5f
            val isTranscriptOpen = state.isTranscriptAvailable && state.isTranscriptVisible
            Column(
                Modifier
                    .fillMaxSize()
                    .pointerInput(isTranscriptOpen, onCloseTranscript) {
                        if (isTranscriptOpen) detectTapGestures { onCloseTranscript() }
                    }
            ) {
                CallStatusHeader(
                    title = title,
                    presentation = state.presentation,
                    modifier = Modifier.heightIn(max = headerHeight).verticalScroll(rememberScrollState()),
                    durationContent = durationContent,
                    isMuted = state.isMuted,
                    activityType = state.activityType,
                    activityIndex = activityIndex,
                    onShowTitle = onShowTitle,
                    isCompact = state.isTranscriptVisible,
                    activityLevel = activityLevel,
                    activityRole = activityRole,
                    goalNumber = goalNumber,
                    goalTitle = goalTitle,
                    isReplay = isReplay,
                    shouldSavePractice = shouldSavePractice
                )
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val avatarSize =
                        minOf(maxWidth - 48.dp, (maxHeight - 80.dp).coerceAtLeast(0.dp), 240.dp).coerceAtLeast(0.dp)
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (avatarSize > 0.dp)
                            CallAvatar(
                                presentation = state.presentation,
                                modifier = Modifier.size(avatarSize),
                                isMuted = state.isMuted
                            )
                        if (!isPaused) {
                            audioMeter(Modifier.padding(top = 16.dp))
                        }
                        if (isPaused) {
                            DetailText(
                                text =
                                    stringResource(
                                        when {
                                            isReconnecting -> R.string.call_reconnecting_notice
                                            state.isResuming -> R.string.call_resuming
                                            else -> R.string.call_paused
                                        }
                                    ),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
                if (isTranscriptOpen) {
                    CallTranscriptSheet(
                        messages = state.messages,
                        dictionary = state.dictionary,
                        listState = transcriptListState,
                        onClose = onCloseTranscript,
                        onSelectWord = onSelectTranscriptWord,
                        onShowWordHint = onShowTranscriptWordHint,
                        hasReachedTranscriptLimit = state.hasReachedTranscriptLimit,
                        hintWord = state.transcriptHintWord,
                        onCloseDictionary = onCloseDictionary,
                        onPlayDictionaryWord = onPlayDictionaryWord,
                        onSaveDictionaryWord = onSaveDictionaryWord,
                        onRetryDictionary = onRetryDictionary,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(320.dp),
                        initialDictionaryAnchorTop = initialDictionaryAnchorTop,
                        onStopPronunciation = onStopDictionaryWord
                    )
                }
                if (state.isTranscriptAvailable &&
                    !state.isTranscriptVisible &&
                    !isReady &&
                    !isConnecting) {
                    CallTranscriptPeekBar(
                        latestMessage = state.messages.lastOrNull(),
                        onOpenTranscript = onOpenTranscript
                    )
                }
                CallControls(
                    isMuted = state.isMuted,
                    isConnecting = isConnecting,
                    onToggleMute = onToggleMute,
                    onEndCall = if (isReady) onReturnToPreparation else onEndCall,
                    onToggleTranscript = if (isTranscriptOpen) onCloseTranscript else onOpenTranscript,
                    isTranscriptAvailable = state.isTranscriptAvailable,
                    isReady = isReady,
                    isMicrophoneAvailable = !isPaused && !isReconnecting,
                    isTranscriptVisible = state.isTranscriptVisible
                )
            }
        }
        when (state.activeDialog) {
            CallDialog.EndConfirmation ->
                CallEndConfirmation(
                    activityType = state.activityType,
                    hasUserSpeech = state.hasUserSpeech,
                    hasInterimOnlySpeech = state.hasInterimOnlySpeech,
                    isReplay = isReplay,
                    shouldSavePractice = shouldSavePractice,
                    onConfirmEndCall = onConfirmEndCall,
                    onContinueCall = onContinueCall
                )
            CallDialog.Title ->
                MessageDialog(
                    title = stringResource(R.string.call_full_title_dialog_title),
                    description = title,
                    onDismiss = onHideTitle,
                    content = {
                        BodyText(
                            text = stringResource(R.string.call_full_title_dialog_notice),
                            textAlign = TextAlign.Center
                        )
                    }
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.content_close),
                        onClick = onHideTitle
                    )
                }
            null -> Unit
        }
    }
}

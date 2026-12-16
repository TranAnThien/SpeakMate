package com.project.speakmate.data.session

import com.project.speakmate.data.remote.ai.GeminiLiveEvent
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.domain.model.CallInterruption
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.domain.model.CallSessionState
import com.project.speakmate.domain.model.CallState
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.domain.rules.CallTerminalRules
import com.project.speakmate.domain.rules.CallTimingRules
import com.project.speakmate.utils.AppConstant
import com.project.speakmate.utils.extension.default
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield

class CallSessionManager(
    private val createMedia: () -> CallSessionMedia,
    dispatcher: CoroutineDispatcher,
    private val nowMillis: () -> Long,
    private val epochMillis: () -> Long = System::currentTimeMillis,
    private val saveActiveMarker: (String) -> Unit = {},
    private val removeActiveMarker: (String) -> Unit = {}
) {
    companion object {
        private const val SETUP_TIMEOUT_MILLIS = 15_000L
        private const val RESPONSE_TIMEOUT_MILLIS = 20_000L
        private const val SILENCE_DELAY_MILLIS = 8_000L
        private const val FREE_PRACTICE_REMINDER =
            "${AppConstant.CALL_USER_SILENT} Speak now in English only. Help me answer your last question " +
                "by offering two short choices that fit the situation. Ask one question, then wait."
        private const val TRAINING_REMINDER =
            "${AppConstant.CALL_USER_SILENT} Speak now in English only. Ask your last question in simpler words. " +
                "Do not suggest an answer."
        private const val PAUSE_TIMEOUT_MILLIS = 30_000L
        private const val RESUME_TURN_TIMEOUT_MILLIS = 4_000L
        private const val RECONNECT_WINDOW_MILLIS = 30_000L
        private const val FINALIZE_WINDOW_MILLIS = 3_000L
        private const val MAX_SERVER_EVENTS = 256
    }

    private val markerOwnerId = UUID.randomUUID().toString()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val isClosed = AtomicBoolean(false)
    private val mediaRevision = AtomicLong()
    private val uplinkRevision = AtomicLong()
    private val commands = Channel<() -> Unit>(Channel.UNLIMITED)
    private val reconnectPolicy = ReconnectPolicy()
    private val mutableSessionState = MutableStateFlow(CallSessionState())
    val sessionState = mutableSessionState.asStateFlow()
    private val activeAudioLevel = MutableStateFlow<StateFlow<Float>?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val audioLevel =
        activeAudioLevel
            .flatMapLatest { it ?: flowOf(0f) }
            .stateIn(scope = scope, started = SharingStarted.Eagerly, initialValue = 0f)
    private var isForeground = false
    private var session: CallSession? = null

    init {
        scope.launch { for (command in commands) command() }
    }

    fun startCall(systemPrompt: String, activityType: CallActivityType) {
        val revision = mediaRevision.get()
        commands.trySend command@{
            if (!isMediaCurrent(revision) || !isForeground || session != null) return@command
            val media =
                try {
                    createMedia()
                } catch (_: Exception) {
                    mutableSessionState.value =
                        CallSessionState(
                            state = CallState.FAILED,
                            failure = CallFailure.CONFIGURATION,
                            outcome = CallOutcome.FAILED
                        )
                    return@command
                }
            val current =
                CallSession(
                    media = media,
                    events = Channel(MAX_SERVER_EVENTS),
                    scope = createSessionScope(),
                    callingAtMillis = nowMillis(),
                    mediaRevision = revision,
                    systemPrompt = systemPrompt,
                    activityType = activityType
                )
            session = current
            mutableSessionState.value = CallSessionState(state = CallState.CALLING)
            try {
                current.media.configureAssessmentRecording(current.activityType) {
                    commands.trySend {
                        if (session === current && canOpenAudio(current)) {
                            mutableSessionState.update { it.copy(hasReachedAssessmentAudioLimit = true) }
                            requestEnd(current)
                        }
                    }
                }
                connect(current)
            } catch (cancellation: CancellationException) {
                finish(current)
                throw cancellation
            } catch (_: Exception) {
                finish(current, CallFailure.CONFIGURATION)
            }
        }
    }

    fun toggleMute() {
        if (mutableSessionState.value.state != CallState.ACTIVE) return
        val attemptRevision = mediaRevision.get()
        val microphoneRevision = uplinkRevision.incrementAndGet()
        commands.trySend command@{
            val current = session ?: return@command
            val state = mutableSessionState.value
            if (state.state != CallState.ACTIVE ||
                state.interruption != null ||
                current.isFinalizing ||
                current.mediaRevision != attemptRevision ||
                !canOpenAudio(current))
                return@command
            val isMuted = !state.isMuted
            runMediaOperation(current) {
                if (isMuted) {
                    current.media.suspendUplink()
                    current.media.finishAudioInput()
                } else {
                    if (!current.pronunciation.isCallAudioHeld) enableUplink(current, microphoneRevision)
                    current.media.getConnectionFailure()?.let { failure ->
                        handleTransportFailure(current, failure)
                        return@command
                    }
                }
                mutableSessionState.update { it.copy(isMuted = isMuted) }
                updateSilenceTimer(current)
            }
        }
    }

    fun setForeground(isForeground: Boolean, isMicrophoneSettingsOpen: Boolean = false) {
        if (!isForeground) revokeMedia()
        commands.trySend command@{
            this.isForeground = isForeground
            val current = session ?: return@command
            if (current.isFinalizing) return@command
            if (isForeground) {
                if (mutableSessionState.value.interruption != CallInterruption.MICROPHONE && hasPauseExpired())
                    finish(current, CallFailure.PAUSE_EXPIRED)
                return@command
            }
            when (mutableSessionState.value.state) {
                CallState.CALLING -> finish(current)
                CallState.ACTIVE ->
                    pause(
                        current = current,
                        shouldKeepMicrophoneRecovery =
                            isMicrophoneSettingsOpen &&
                                mutableSessionState.value.interruption == CallInterruption.MICROPHONE
                    )
                CallState.PAUSED -> {
                    current.resumeJob = current.resumeJob.cancelled()
                    current.shouldResumeAfterReconnect = false
                    if (!isMicrophoneSettingsOpen &&
                        mutableSessionState.value.interruption == CallInterruption.MICROPHONE) {
                        pause(current)
                        return@command
                    }
                    current.media.suspendMedia()
                    mutableSessionState.update { it.copy(isResuming = false) }
                }
                else -> Unit
            }
        }
    }

    fun resumeCall() {
        val revision = mediaRevision.get()
        commands.trySend command@{
            val current = session ?: return@command
            val state = mutableSessionState.value
            if (state.state == CallState.ACTIVE && state.interruption == CallInterruption.MICROPHONE) {
                if (!isForeground || !isMediaCurrent(revision) || current.isFinalizing) return@command
                if (canRecoverMicrophone(current)) {
                    setMicrophoneSilenced(current = current, isSilenced = false)
                } else {
                    mutableSessionState.update { it.copy(hasMicrophoneRecoveryFailed = true) }
                }
                return@command
            }
            if (state.state != CallState.PAUSED ||
                state.interruption == CallInterruption.NETWORK ||
                current.isFinalizing ||
                !isForeground ||
                !isMediaCurrent(revision) ||
                current.resumeJob?.isActive == true)
                return@command
            current.mediaRevision = revision
            val isMicrophoneRecovery = state.interruption == CallInterruption.MICROPHONE
            if (isMicrophoneRecovery && !canRecoverMicrophone(current)) {
                mutableSessionState.update { it.copy(hasMicrophoneRecoveryFailed = true) }
                return@command
            }
            val failure =
                when {
                    !isMicrophoneRecovery && hasPauseExpired() -> CallFailure.PAUSE_EXPIRED
                    !current.media.hasMicrophonePermission() -> CallFailure.MICROPHONE_PERMISSION
                    else -> current.media.getConnectionFailure()
                }
            if (failure != null) {
                finish(current, failure)
                return@command
            }
            mutableSessionState.update { it.copy(isResuming = true, hasNetworkRecoveredWhilePaused = false) }
            val generation = ++current.audioGeneration
            current.resumeJob = current.scope.launch { resumeAudio(current, generation) }
        }
    }

    fun playPronunciation(text: String) {
        commands.trySend command@{
            val current = session ?: return@command
            val state = mutableSessionState.value.state
            if (current.isFinalizing || text.isBlank() || state != CallState.ACTIVE && state != CallState.PAUSED)
                return@command
            if (current.pronunciation.isPronouncing && mutableSessionState.value.pronunciationText == text)
                return@command
            if (!current.pronunciation.isPronouncing) holdCallAudio(current)
            mutableSessionState.update { it.copy(pronunciation = PronunciationState.LOADING, pronunciationText = text) }
            current.pronunciation.play(
                scope = current.scope,
                media = current.media,
                text = text,
                dispatch = { action -> commands.trySend { if (session === current) action() } },
                onStarted = { mutableSessionState.update { it.copy(pronunciation = PronunciationState.PLAYING) } },
                onFinished = { isSuccess ->
                    releaseCallAudio(current)
                    mutableSessionState.update {
                        it.copy(
                            pronunciation = if (isSuccess) PronunciationState.IDLE else PronunciationState.FAILED,
                            pronunciationText = if (isSuccess) "" else it.pronunciationText
                        )
                    }
                }
            )
        }
    }

    fun stopPronunciation() {
        commands.trySend command@{
            val current = session ?: return@command
            if (!current.pronunciation.isPronouncing) {
                mutableSessionState.update {
                    if (it.pronunciation == PronunciationState.FAILED)
                        it.copy(pronunciation = PronunciationState.IDLE, pronunciationText = "")
                    else it
                }
                return@command
            }
            cancelPronunciation(current)
            releaseCallAudio(current)
        }
    }

    fun endCall() {
        revokeMedia()
        commands.trySend { session?.let(::requestEnd) }
    }

    fun close() {
        if (!isClosed.compareAndSet(false, true)) return
        runSupportOperation { removeActiveMarker(markerOwnerId) }
        revokeMedia()
        commands.trySend {
            try {
                val current = session
                if (current != null) finish(current) else mutableSessionState.update { it.copy(isClosed = true) }
            } finally {
                commands.cancel()
                scope.cancel()
            }
        }
    }

    private fun createSessionScope(): CoroutineScope =
        CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext.job))

    private fun connect(current: CallSession) {
        if (!current.media.hasMicrophonePermission()) {
            finish(current, CallFailure.MICROPHONE_PERMISSION)
            return
        }
        current.scope.launch { for (event in current.events) handleEvent(current, event) }
        startTimeout(current = current, delayMillis = SETUP_TIMEOUT_MILLIS, failure = CallFailure.TIMEOUT)
        val generation = ++current.connectionGeneration
        current.media.connect(
            systemPrompt = current.systemPrompt,
            onEvent = { event -> receiveEvent(current = current, generation = generation, event = event) },
            onFailure = { failure -> receiveFailure(current = current, generation = generation, failure = failure) }
        )
    }

    private fun receiveEvent(current: CallSession, generation: Long, event: GeminiLiveEvent) {
        if (current.connectionGeneration != generation) return
        if (current.events.trySend(event).isFailure) {
            commands.trySend { finish(current, CallFailure.PLAYBACK_BACKLOG) }
        }
    }

    private fun receiveFailure(current: CallSession, generation: Long, failure: CallFailure) {
        commands.trySend { if (current.connectionGeneration == generation) handleTransportFailure(current, failure) }
    }

    private fun handleTransportFailure(current: CallSession, failure: CallFailure) {
        if (session !== current) return
        val state = mutableSessionState.value
        when {
            current.isFinalizing -> finish(current = current, isEndedByUser = true)
            failure == CallFailure.NETWORK &&
                state.startedAtMillis != null &&
                current.resumptionHandle != null &&
                (state.state == CallState.ACTIVE || state.state == CallState.PAUSED) -> scheduleReconnect(current)
            else -> finish(current, failure)
        }
    }

    private fun scheduleReconnect(current: CallSession) {
        val now = nowMillis()
        val state = mutableSessionState.value
        if (state.interruption != CallInterruption.NETWORK) {
            current.disconnectedAtMillis = now
            current.reconnectAttempt = 0
            current.shouldResumeAfterReconnect = state.state == CallState.ACTIVE
            current.microphoneJob?.cancel()
            if (state.state == CallState.ACTIVE) {
                pause(current)
                if (session !== current) return
                startTimeout(current = current, delayMillis = RECONNECT_WINDOW_MILLIS, failure = CallFailure.NETWORK)
            }
            mutableSessionState.update {
                it.copy(
                    interruption = CallInterruption.NETWORK,
                    isResuming = false,
                    hasNetworkRecoveredWhilePaused = false
                )
            }
        }
        val remainingMillis = RECONNECT_WINDOW_MILLIS - (now - current.disconnectedAtMillis.default(now))
        if (remainingMillis <= 0L) {
            finish(current, CallFailure.NETWORK)
            return
        }
        val delayMillis = reconnectPolicy.getDelayMillis(current.reconnectAttempt++).coerceAtMost(remainingMillis)
        current.reconnectJob?.cancel()
        current.reconnectJob =
            current.scope.launch {
                delay(delayMillis)
                reconnect(current)
            }
    }

    private fun reconnect(current: CallSession) {
        val handle = current.resumptionHandle
        if (session !== current || mutableSessionState.value.interruption != CallInterruption.NETWORK || handle == null)
            return
        val generation = ++current.connectionGeneration
        try {
            current.media.reconnect(
                systemPrompt = current.systemPrompt,
                resumptionHandle = handle,
                onEvent = { event -> receiveEvent(current = current, generation = generation, event = event) },
                onFailure = { failure ->
                    receiveFailure(current = current, generation = generation, failure = failure)
                }
            )
        } catch (_: Exception) {
            scheduleReconnect(current)
        }
    }

    private fun completeReconnect(current: CallSession) {
        current.reconnectJob = current.reconnectJob.cancelled()
        current.timeoutJob?.cancel()
        current.disconnectedAtMillis = null
        current.reconnectAttempt = 0
        val shouldResume = current.shouldResumeAfterReconnect && canOpenAudio(current)
        current.shouldResumeAfterReconnect = false
        mutableSessionState.update {
            it.copy(interruption = null, hasNetworkRecoveredWhilePaused = !shouldResume)
        }
        if (shouldResume) {
            openAudio(current)
            return
        }
        val pausedAt = mutableSessionState.value.pausedAtMillis ?: return
        startTimeout(
            current = current,
            delayMillis = (PAUSE_TIMEOUT_MILLIS - (nowMillis() - pausedAt)).coerceAtLeast(0L),
            failure = CallFailure.PAUSE_EXPIRED
        )
    }

    private fun requestEnd(current: CallSession) {
        if (current.isFinalizing) return
        val state = mutableSessionState.value
        val canFinalize =
            state.startedAtMillis != null &&
                state.interruption != CallInterruption.NETWORK &&
                current.transcript.hasOpenUserTurn &&
                current.media.getConnectionFailure() == null
        if (canFinalize) beginFinalize(current) else finish(current = current, isEndedByUser = true)
    }

    private fun beginFinalize(current: CallSession) {
        val now = nowMillis()
        current.isFinalizing = true
        current.endRequestedAtMillis = now
        current.timeoutJob?.cancel()
        current.resumeJob?.cancel()
        current.reconnectJob?.cancel()
        current.microphoneJob?.cancel()
        cancelPronunciation(current)
        current.speechEvidence.endSpeech(now)
        runMediaOperation(current) {
            current.media.suspendUplink()
            current.media.finishAudioInput()
            interruptPlayback(current = current, closeUserTurn = false)
            closeAudio(current)
        }
        if (session !== current) return
        publishSpeechEvidence(current)
        publishTranscript(current)
        mutableSessionState.update {
            it.copy(
                isFinalizing = true,
                endedAtMillis = now,
                isPlaying = false,
                isProcessing = false,
                isAiInterrupted = false,
                interruption = null
            )
        }
        current.timeoutJob =
            current.scope.launch {
                delay(FINALIZE_WINDOW_MILLIS)
                finish(current = current, isEndedByUser = true)
            }
    }

    private suspend fun resumeAudio(current: CallSession, generation: Long) {
        var downlinkFailure: CallFailure? = null
        val hasTurnBoundary =
            try {
                withTimeoutOrNull(RESUME_TURN_TIMEOUT_MILLIS) {
                    do {
                        current.media.awaitTurnBoundary()
                        if (!canOpenAudio(current)) return@withTimeoutOrNull false
                        downlinkFailure = current.media.enableDownlink(generation = generation, requiresIdleTurn = true)
                        if (downlinkFailure == CallFailure.TIMEOUT) yield()
                    } while (downlinkFailure == CallFailure.TIMEOUT)
                    true
                } == true
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                if (canOpenAudio(current)) finish(current, CallFailure.NETWORK)
                return
            }
        if (!canOpenAudio(current)) return
        val failure = if (hasTurnBoundary) downlinkFailure else CallFailure.RESUME_TIMEOUT
        if (failure != null) finish(current, failure) else openAudio(current, enabledDownlinkGeneration = generation)
    }

    private fun handleEvent(current: CallSession, event: GeminiLiveEvent) {
        val state = mutableSessionState.value.state
        val canHandleAudio = state == CallState.ACTIVE && canOpenAudio(current)
        when (event) {
            GeminiLiveEvent.SetupComplete ->
                when {
                    state == CallState.CALLING -> openAudio(current)
                    mutableSessionState.value.interruption == CallInterruption.NETWORK -> completeReconnect(current)
                }
            is GeminiLiveEvent.SpeechActivity ->
                handleSpeechActivity(current = current, event = event, canHandleAudio = canHandleAudio)
            is GeminiLiveEvent.Content -> {
                if (canHandleAudio) handleContent(current, event)
            }
            is GeminiLiveEvent.InputTranscription -> handleInputTranscription(current, event)
            is GeminiLiveEvent.OutputTranscription -> {
                if (!canHandleAudio || event.playbackGeneration != current.audioGeneration) return
                if (!current.transcript.hasOpenAiTurn) current.media.markPlaybackTurn()
                current.transcript.appendAiText(event.text, event.isFinished)
                publishTranscript(current)
            }
            is GeminiLiveEvent.Interrupted -> {
                if (!canHandleAudio || event.playbackGeneration != current.audioGeneration) return
                interruptPlayback(current = current, closeUserTurn = false)
                publishTranscript(current)
                mutableSessionState.update { it.copy(isAiInterrupted = true, isPlaying = false) }
            }
            is GeminiLiveEvent.ResumptionUpdate -> {
                if (session === current && event.isResumable) current.resumptionHandle = event.handle
            }
        }
    }

    private fun handleSpeechActivity(
        current: CallSession,
        event: GeminiLiveEvent.SpeechActivity,
        canHandleAudio: Boolean
    ) {
        if (!canHandleAudio || event.playbackGeneration != current.audioGeneration) return
        if (event.isSpeaking) {
            onLearnerSpeech(current)
            current.timeoutJob?.cancel()
            current.speechEvidence.startSpeech(nowMillis())
            current.transcript.startUserTurn()
            publishTranscript(current)
        } else {
            startTimeout(
                current = current,
                delayMillis = RESPONSE_TIMEOUT_MILLIS,
                failure = CallFailure.RESPONSE_TIMEOUT
            )
            current.speechEvidence.endSpeech(nowMillis())
        }
        mutableSessionState.update {
            it.copy(isProcessing = !event.isSpeaking, isAiInterrupted = it.isAiInterrupted && event.isSpeaking)
        }
        publishSpeechEvidence(current)
    }

    private fun handleInputTranscription(current: CallSession, event: GeminiLiveEvent.InputTranscription) {
        if (session === current && mutableSessionState.value.startedAtMillis != null) {
            if (event.text.isNotBlank() && !current.transcript.hasOpenUserTurn) onLearnerSpeech(current)
            current.speechEvidence.recordUserTranscript(text = event.text, isFinished = event.isFinished)
            publishSpeechEvidence(current)
            current.transcript.appendUserText(event.text, event.isFinished)
            publishTranscript(current)
            if (current.isFinalizing && !current.transcript.hasOpenUserTurn)
                finish(current = current, isEndedByUser = true)
        }
    }

    private fun handleContent(current: CallSession, content: GeminiLiveEvent.Content) {
        if (content.playbackGeneration != current.audioGeneration) return
        if (content.hasModelTurn) {
            current.isTurnFinished = false
            current.silenceJob = current.silenceJob.cancelled()
            current.speechEvidence.recordModelTurn()
            publishSpeechEvidence(current)
            if (!current.transcript.hasOpenAiTurn) current.media.markPlaybackTurn()
            current.transcript.startAiTurn()
            mutableSessionState.update { if (it.isAiInterrupted) it.copy(isAiInterrupted = false) else it }
        }
        for (chunk in content.audio) {
            if (!current.media.enqueuePlayback(chunk)) {
                finish(current, CallFailure.PLAYBACK_BACKLOG)
                return
            }
        }
        val isTurnEnded = content.isTurnFinished || content.isWaitingForInput
        if (isTurnEnded) current.transcript.closeAiTurn()
        publishTranscript(current)
        if (isTurnEnded) {
            current.timeoutJob?.cancel()
            mutableSessionState.update { it.copy(isProcessing = false) }
            current.isTurnFinished = true
            updateSilenceTimer(current)
        } else if (content.hasModelTurn) {
            startTimeout(
                current = current,
                delayMillis = RESPONSE_TIMEOUT_MILLIS,
                failure = CallFailure.RESPONSE_TIMEOUT
            )
            mutableSessionState.update { it.copy(isProcessing = content.audio.isEmpty() && !it.isPlaying) }
        }
    }

    private fun openAudio(current: CallSession, enabledDownlinkGeneration: Long? = null) {
        if (!canOpenAudio(current)) return
        if (!current.media.hasMicrophonePermission()) {
            finish(current, CallFailure.MICROPHONE_PERMISSION)
            return
        }
        val audioGeneration = enabledDownlinkGeneration ?: ++current.audioGeneration
        val revision = current.mediaRevision
        val isMediaCurrent = { isMediaCurrent(revision) }
        val isResuming = mutableSessionState.value.state == CallState.PAUSED
        fun closeIfStale(): Boolean {
            if (canOpenAudio(current)) return false
            closeAudio(current)
            return true
        }
        runMediaOperation(current) {
            val audioLevel = openMediaAudio(current, audioGeneration)
            if (closeIfStale()) return
            val downlinkFailure =
                if (enabledDownlinkGeneration != null) current.media.getConnectionFailure()
                else current.media.enableDownlink(generation = audioGeneration, requiresIdleTurn = false)
            if (downlinkFailure != null) {
                finish(current, downlinkFailure)
                return
            }
            if (closeIfStale()) return
            current.media.startPlayback(current.scope, isMediaCurrent) { isPlaying ->
                commands.trySend {
                    if (canOpenAudio(current) && audioGeneration == current.audioGeneration) {
                        mutableSessionState.update { it.copy(isPlaying = isPlaying) }
                        if (isPlaying) current.hasPlayedResponse = true
                        updateSilenceTimer(current)
                    }
                }
            }
            if (!mutableSessionState.value.isMuted) enableUplink(current, uplinkRevision.get())
            val activeAt = nowMillis()
            val activationFailure =
                when {
                    isResuming &&
                        mutableSessionState.value.interruption != CallInterruption.MICROPHONE &&
                        hasPauseExpired() -> CallFailure.PAUSE_EXPIRED
                    !isResuming && activeAt - current.callingAtMillis >= SETUP_TIMEOUT_MILLIS -> CallFailure.TIMEOUT
                    else -> current.media.getConnectionFailure()
                }
            if (closeIfStale()) return
            if (activationFailure != null) {
                finish(current, activationFailure)
                return
            }
            activate(current = current, audioLevel = audioLevel, activeAt = activeAt)
        }
    }

    private fun openMediaAudio(current: CallSession, audioGeneration: Long): StateFlow<Float> {
        return current.media.openAudio(
            onFailure = { failure ->
                commands.trySend {
                    if (canOpenAudio(current) && audioGeneration == current.audioGeneration) {
                        finish(
                            current,
                            if (current.media.hasMicrophonePermission()) failure else CallFailure.MICROPHONE_PERMISSION
                        )
                    }
                }
            },
            onInterrupted = {
                commands.trySend {
                    if (canOpenAudio(current) &&
                        audioGeneration == current.audioGeneration &&
                        mutableSessionState.value.state == CallState.ACTIVE &&
                        !current.isFinalizing) {
                        revokeMedia()
                        pause(current)
                    }
                }
            },
            onMicrophoneSilenced = { isSilenced ->
                commands.trySend {
                    if (canOpenAudio(current) && audioGeneration == current.audioGeneration) {
                        setMicrophoneSilenced(current, isSilenced)
                    }
                }
            }
        )
    }

    private fun setMicrophoneSilenced(current: CallSession, isSilenced: Boolean) {
        val state = mutableSessionState.value
        if (state.state != CallState.ACTIVE || current.isFinalizing) return
        if (isSilenced) {
            if (state.interruption == CallInterruption.MICROPHONE) return
            current.silenceJob = current.silenceJob.cancelled()
            current.speechEvidence.endSpeech(nowMillis())
            publishSpeechEvidence(current)
            runMediaOperation(current) {
                current.media.blockUplink()
                current.media.finishAudioInput()
            }
            if (session !== current) return
            mutableSessionState.update {
                it.copy(interruption = CallInterruption.MICROPHONE, hasMicrophoneRecoveryFailed = false)
            }
            current.microphoneJob?.cancel()
            current.microphoneJob =
                current.scope.launch {
                    delay(CallTimingRules.MICROPHONE_WINDOW_MILLIS)
                    if (session === current) {
                        mutableSessionState.update { it.copy(hasMicrophoneRecoveryExpired = true) }
                        finish(current, CallFailure.MICROPHONE_PERMISSION)
                    }
                }
            return
        }
        if (state.interruption != CallInterruption.MICROPHONE) return
        current.microphoneJob = current.microphoneJob.cancelled()
        mutableSessionState.update { it.copy(interruption = null, hasMicrophoneRecoveryFailed = false) }
        if (shouldSendMicrophone(current)) runMediaOperation(current) { enableUplink(current, uplinkRevision.get()) }
        updateSilenceTimer(current)
    }

    private fun holdCallAudio(current: CallSession) {
        if (mutableSessionState.value.state != CallState.ACTIVE || !canOpenAudio(current)) return
        current.pronunciation.beginHold()
        current.silenceJob = current.silenceJob.cancelled()
        runSupportOperation {
            current.media.suspendUplink()
            current.media.finishAudioInput()
            current.media.setPlaybackPaused(isPaused = true)
        }
    }

    private fun releaseCallAudio(current: CallSession) {
        if (!current.pronunciation.releaseHold()) return
        val state = mutableSessionState.value
        if (state.state != CallState.ACTIVE || current.isFinalizing || !canOpenAudio(current)) return
        runSupportOperation {
            current.media.setPlaybackPaused(isPaused = false)
            if (shouldSendMicrophone(current)) enableUplink(current, uplinkRevision.get())
        }
        updateSilenceTimer(current)
    }

    private fun cancelPronunciation(current: CallSession) {
        if (!current.pronunciation.cancel()) return
        runSupportOperation { current.media.stopPronunciation() }
        mutableSessionState.update { it.copy(pronunciation = PronunciationState.IDLE, pronunciationText = "") }
    }

    private inline fun <T> runSupportOperation(onError: () -> T, operation: () -> T): T =
        try {
            operation()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            onError()
        }

    private inline fun runSupportOperation(operation: () -> Unit) {
        runSupportOperation(onError = {}, operation = operation)
    }

    private fun activate(current: CallSession, audioLevel: StateFlow<Float>, activeAt: Long) {
        val isFirstActivation = mutableSessionState.value.startedAtMillis == null
        if (isFirstActivation) runSupportOperation { saveActiveMarker(markerOwnerId) }
        current.timeoutJob?.cancel()
        if (mutableSessionState.value.interruption == CallInterruption.MICROPHONE) {
            current.microphoneJob = current.microphoneJob.cancelled()
        }
        activeAudioLevel.value = audioLevel
        val startedAtEpochMillis = mutableSessionState.value.startedAtEpochMillis ?: epochMillis()
        mutableSessionState.update {
            val pauseMillis = it.pausedAtMillis?.let { pausedAt -> activeAt - pausedAt }.default(fallback = 0L)
            it.copy(
                state = CallState.ACTIVE,
                startedAtMillis = it.startedAtMillis.default(activeAt),
                startedAtEpochMillis = startedAtEpochMillis,
                pausedAtMillis = null,
                totalPausedMillis = it.totalPausedMillis + pauseMillis,
                hasNetworkRecoveredWhilePaused = false,
                isResuming = false,
                isProcessing = false,
                interruption =
                    it.interruption.takeUnless { interruption -> interruption == CallInterruption.MICROPHONE },
                hasMicrophoneRecoveryFailed = false
            )
        }
        if (isFirstActivation && canOpenAudio(current)) current.media.sendText(AppConstant.CALL_SESSION_START)
    }

    private fun onLearnerSpeech(current: CallSession) {
        current.hasReminded = false
        current.hasPlayedResponse = false
        current.isTurnFinished = false
        current.silenceJob = current.silenceJob.cancelled()
    }

    private fun updateSilenceTimer(current: CallSession) {
        val reminder = when (current.activityType) {
            CallActivityType.FREE_PRACTICE -> FREE_PRACTICE_REMINDER
            CallActivityType.TRAINING_UNIT -> TRAINING_REMINDER
            else -> return
        }
        if (!canRemind(current)) {
            current.silenceJob = current.silenceJob.cancelled()
            return
        }
        if (current.silenceJob?.isActive == true) return
        current.silenceJob = current.scope.launch {
            delay(SILENCE_DELAY_MILLIS)
            if (!canRemind(current)) return@launch
            runMediaOperation(current) { current.hasReminded = current.media.sendText(reminder) }
        }
    }

    private fun canRemind(current: CallSession): Boolean {
        val state = mutableSessionState.value
        return current.isTurnFinished && current.hasPlayedResponse && !current.hasReminded &&
            state.state == CallState.ACTIVE && !state.isPlaying && !state.isProcessing && !state.isUserSpeaking &&
            !current.isFinalizing && canOpenAudio(current) && shouldSendMicrophone(current)
    }

    private fun pause(current: CallSession, shouldKeepMicrophoneRecovery: Boolean = false) {
        val now = nowMillis()
        if (!shouldKeepMicrophoneRecovery) {
            current.microphoneJob = current.microphoneJob.cancelled()
        }
        cancelPronunciation(current)
        current.pronunciation.releaseHold()
        current.speechEvidence.endSpeech(now)
        publishSpeechEvidence(current)
        interruptPlayback(current = current, closeUserTurn = true)
        publishTranscript(current)
        runMediaOperation(current) {
            current.media.suspendMedia()
            current.media.finishAudioInput()
            closeAudio(current)
            mutableSessionState.update {
                it.copy(
                    state = CallState.PAUSED,
                    pausedAtMillis = now,
                    isPlaying = false,
                    isProcessing = false,
                    isResuming = false,
                    isAiInterrupted = false,
                    hasNetworkRecoveredWhilePaused = false,
                    interruption = if (shouldKeepMicrophoneRecovery) CallInterruption.MICROPHONE else null
                )
            }
            if (!shouldKeepMicrophoneRecovery)
                startTimeout(current = current, delayMillis = PAUSE_TIMEOUT_MILLIS, failure = CallFailure.PAUSE_EXPIRED)
        }
    }

    private inline fun runMediaOperation(current: CallSession, operation: () -> Unit) {
        try {
            operation()
        } catch (cancellation: CancellationException) {
            finish(current)
            throw cancellation
        } catch (_: SecurityException) {
            finish(current, CallFailure.MICROPHONE_PERMISSION)
        } catch (_: Exception) {
            finish(current, CallFailure.AUDIO)
        }
    }

    private fun shouldSendMicrophone(current: CallSession): Boolean {
        val state = mutableSessionState.value
        return !state.isMuted && !current.pronunciation.isCallAudioHeld && state.interruption == null
    }

    private fun interruptPlayback(current: CallSession, closeUserTurn: Boolean) {
        current.silenceJob = current.silenceJob.cancelled()
        current.hasPlayedResponse = false
        current.isTurnFinished = false
        val playedRatio = current.media.clearPlayback()
        if (closeUserTurn) current.transcript.interruptOpenTurns(playedRatio)
        else current.transcript.interruptAiTurn(playedRatio)
    }

    private fun canOpenAudio(current: CallSession): Boolean =
        session === current && isForeground && isMediaCurrent(current.mediaRevision)

    private fun enableUplink(current: CallSession, revision: Long) {
        val attemptRevision = current.mediaRevision
        current.media.enableUplink(current.scope) {
            isMediaCurrent(attemptRevision) && uplinkRevision.get() == revision
        }
    }

    private fun isMediaCurrent(revision: Long): Boolean = !isClosed.get() && mediaRevision.get() == revision

    private fun revokeMedia() {
        mediaRevision.incrementAndGet()
    }

    private fun hasPauseExpired(): Boolean {
        val pausedAt = mutableSessionState.value.pausedAtMillis ?: return false
        return nowMillis() - pausedAt >= PAUSE_TIMEOUT_MILLIS
    }

    private fun startTimeout(current: CallSession, delayMillis: Long, failure: CallFailure) {
        current.timeoutJob?.cancel()
        current.timeoutJob =
            current.scope.launch {
                delay(delayMillis)
                val isUnconditional = failure == CallFailure.PAUSE_EXPIRED || failure == CallFailure.NETWORK
                if (isUnconditional || canOpenAudio(current)) finish(current, failure)
            }
    }

    private fun publishSpeechEvidence(current: CallSession) {
        val evidence = current.speechEvidence
        mutableSessionState.update {
            if (it.isUserSpeaking == evidence.isUserSpeaking &&
                it.hasUserSpeech == evidence.hasUserSpeech &&
                it.hasInterimOnlySpeech == evidence.hasInterimOnlySpeech) it
            else it.copy(
                isUserSpeaking = evidence.isUserSpeaking,
                hasUserSpeech = evidence.hasUserSpeech,
                hasInterimOnlySpeech = evidence.hasInterimOnlySpeech
            )
        }
    }

    private fun publishTranscript(current: CallSession) {
        val transcript = current.transcript.snapshot()
        val hasReachedTranscriptLimit = current.transcript.hasReachedTranscriptLimit
        mutableSessionState.update {
            if (it.transcript == transcript && it.hasReachedTranscriptLimit == hasReachedTranscriptLimit) it
            else it.copy(transcript = transcript, hasReachedTranscriptLimit = hasReachedTranscriptLimit)
        }
    }

    private fun finish(current: CallSession, failure: CallFailure? = null, isEndedByUser: Boolean = false) {
        if (session !== current) return
        runSupportOperation { removeActiveMarker(markerOwnerId) }
        val now = nowMillis()
        val endedAt = current.endRequestedAtMillis.default(now)
        val isUserEnd = isEndedByUser || current.isFinalizing
        current.speechEvidence.endSpeech(endedAt)
        val playedRatio = runSupportOperation(onError = { 0f }) { current.media.clearPlayback() }
        current.transcript.interruptOpenTurns(playedRatio)
        publishTranscript(current)
        cancelPronunciation(current)
        current.pronunciation.releaseHold()
        mediaRevision.compareAndSet(current.mediaRevision, current.mediaRevision + 1)
        session = null
        current.scope.cancel()
        current.events.cancel()
        current.audioGeneration++
        current.connectionGeneration++
        activeAudioLevel.value = null
        var terminalFailure =
            runSupportOperation(onError = { failure.default(CallFailure.AUDIO) }) {
                current.media.close()
                failure
            }
        var outcome =
            CallTerminalRules.getOutcome(
                failure = terminalFailure,
                isUserEnd = isUserEnd,
                startedAtMillis = mutableSessionState.value.startedAtMillis,
                hasUserSpeech = current.speechEvidence.hasUserSpeech
            )
        runSupportOperation(
            onError = {
                terminalFailure = terminalFailure.default(CallFailure.AUDIO)
                outcome = CallOutcome.FAILED
            }
        ) {
            current.media.finishAssessmentRecording(outcome)
        }
        mutableSessionState.update { previous ->
            CallTerminalRules.toTerminalState(
                previous = previous,
                failure = terminalFailure,
                outcome = outcome,
                endedAtMillis = endedAt,
                hasUserSpeech = current.speechEvidence.hasUserSpeech,
                hasInterimOnlySpeech = current.speechEvidence.hasInterimOnlySpeech,
                assessmentAudioId = current.media.assessmentAudioId,
                assessmentAudioDurationMillis = current.media.assessmentAudioDurationMillis,
                isClosed = isClosed.get()
            )
        }
    }

    private fun closeAudio(current: CallSession) {
        current.audioGeneration++
        activeAudioLevel.value = null
        current.media.closeAudio()
    }

    private fun canRecoverMicrophone(current: CallSession): Boolean =
        current.media.hasMicrophonePermission() && !current.media.isMicrophoneSilenced()

    private fun Job?.cancelled(): Job? {
        this?.cancel()
        return null
    }
}

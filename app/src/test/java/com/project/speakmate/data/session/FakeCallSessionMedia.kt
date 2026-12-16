package com.project.speakmate.data.session

import com.project.speakmate.data.audio.AssessmentAudioFileProvider
import com.project.speakmate.data.audio.AssessmentAudioRecorder
import com.project.speakmate.data.remote.ai.GeminiLiveEvent
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.domain.model.CallOutcome
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

class FakeCallSessionMedia : CallSessionMedia {
    var audioFiles: AssessmentAudioFileProvider? = null
    var recorder: AssessmentAudioRecorder? = null
        private set

    var recordingAudioId: String? = null
        private set

    var recordingFinishCount = 0
        private set

    var activityType = CallActivityType.FREE_PRACTICE
        private set

    var connectedPrompt: String? = null
        private set

    private var onAudioLimit: (() -> Unit)? = null
    override var assessmentAudioId: String? = null
        private set

    override var assessmentAudioDurationMillis: Long? = null
        private set

    private var onEvent: ((GeminiLiveEvent) -> Unit)? = null
    private var onFailure: ((CallFailure) -> Unit)? = null
    private var onInterrupted: (() -> Unit)? = null
    private var onMicrophoneSilenced: ((Boolean) -> Unit)? = null
    val reconnectHandles = mutableListOf<String>()
    val sentTexts = mutableListOf<String>()
    private var onPlayback: ((Boolean) -> Unit)? = null
    var isUplinkBlocked = false
        private set

    var shouldFailReconnect = false
    var shouldFailPronunciation = false
    var shouldDelayPronunciationStart = false
    private var onPronunciationStarted: (() -> Unit)? = null
    val pronouncedTexts = mutableListOf<String>()
    var isPlaybackPaused = false
        private set

    var pronunciationStops = 0
        private set

    private var onPronunciationFinished: ((Boolean) -> Unit)? = null
    val isTurnIdle = MutableStateFlow(true)
    var hasConnection = false
        private set

    var isAudioOpen = false
        private set

    private var isUplinkCurrent: (() -> Boolean)? = null
    val isUplinkEnabled: Boolean
        get() = isUplinkCurrent?.invoke() == true

    var hasPermission = true
    var isMicrophoneBlocked = false
    var shouldFailAudioOpen = false
    var shouldFailClose = false
    var shouldFailRecordingAppend = false
    var shouldSuppressRecordingFailureSignal = false
    private var hasRecordingFailure = false
    var onOpenAudio: () -> Unit = {}
    var onEnableDownlink: (Long) -> Unit = {}
    var onStartCapture: () -> Unit = {}
    var terminalFailure: CallFailure? = null
    var playbackStarts = 0
        private set

    var closeCount = 0
        private set

    var audioCloseCount = 0
        private set

    var playbackGeneration: Long? = null
        private set

    var playbackChunks = 0
        private set

    var playbackPlayedRatio = 0f
    var clearCount = 0
        private set

    var turnMarks = 0
        private set

    override fun isMicrophoneSilenced(): Boolean = isMicrophoneBlocked

    override fun hasMicrophonePermission(): Boolean = hasPermission

    override fun configureAssessmentRecording(activityType: CallActivityType, onLimitReached: () -> Unit) {
        this.activityType = activityType
        onAudioLimit = onLimitReached
    }

    override fun finishAssessmentRecording(outcome: CallOutcome) {
        recordingFinishCount++
        val current = recorder ?: return
        if (hasRecordingFailure) {
            current.delete()
            throw IOException()
        }
        current.close()
        if (outcome == CallOutcome.COMPLETED && current.durationMillis > 0L) {
            assessmentAudioId = recordingAudioId
            assessmentAudioDurationMillis = current.durationMillis
        } else current.delete()
    }

    fun sendMicrophoneChunk(chunk: ByteArray, isAcceptedByProvider: Boolean = true): Boolean {
        if (!isUplinkEnabled || isUplinkBlocked || !isAcceptedByProvider) return false
        return writeRecordingChunk(recorder, chunk)
    }

    fun captureMicrophoneCallback(): (ByteArray) -> Boolean {
        val isCurrent = isUplinkCurrent
        val recording = recorder
        return { chunk -> isCurrent?.invoke() == true && writeRecordingChunk(recording, chunk) }
    }

    fun captureAudioLimitCallback(): () -> Unit = checkNotNull(onAudioLimit)

    private fun writeRecordingChunk(recording: AssessmentAudioRecorder?, chunk: ByteArray): Boolean {
        if (recording == null) return true
        return try {
            if (shouldFailRecordingAppend) throw IOException()
            if (!recording.append(chunk)) return false
            if (recording.isAtLimit) onAudioLimit?.invoke()
            true
        } catch (_: IOException) {
            hasRecordingFailure = true
            if (!shouldSuppressRecordingFailureSignal) onFailure?.invoke(CallFailure.AUDIO)
            false
        }
    }

    override fun markPlaybackTurn() {
        turnMarks++
    }

    override fun setPlaybackPaused(isPaused: Boolean) {
        isPlaybackPaused = isPaused
    }

    override fun speakPronunciation(text: String, onStarted: () -> Unit, onFinished: (Boolean) -> Unit) {
        check(!shouldFailPronunciation)
        pronouncedTexts += text
        onPronunciationStarted = onStarted
        if (!shouldDelayPronunciationStart) onStarted()
        onPronunciationFinished = onFinished
    }

    override fun stopPronunciation() {
        pronunciationStops++
    }

    fun startPronunciation() {
        onPronunciationStarted?.invoke()
    }

    fun finishPronunciation(isSuccess: Boolean) {
        onPronunciationFinished?.invoke(isSuccess)
    }

    fun capturePronunciationCallback(): (Boolean) -> Unit {
        val callback = onPronunciationFinished
        return { isSuccess -> callback?.invoke(isSuccess) }
    }

    override fun clearPlayback(): Float {
        clearCount++
        return playbackPlayedRatio
    }

    override fun connect(systemPrompt: String, onEvent: (GeminiLiveEvent) -> Unit, onFailure: (CallFailure) -> Unit) {
        connectedPrompt = systemPrompt
        this.onEvent = onEvent
        this.onFailure = onFailure
        hasConnection = true
    }

    override fun reconnect(
        systemPrompt: String,
        resumptionHandle: String,
        onEvent: (GeminiLiveEvent) -> Unit,
        onFailure: (CallFailure) -> Unit
    ) {
        reconnectHandles += resumptionHandle
        this.onEvent = onEvent
        this.onFailure = onFailure
        check(!shouldFailReconnect)
        hasConnection = true
    }

    override fun getConnectionFailure(): CallFailure? =
        if (hasConnection) null else terminalFailure ?: CallFailure.NETWORK

    override fun sendText(text: String): Boolean {
        check(hasConnection && isAudioOpen && playbackStarts > 0)
        return sentTexts.add(text)
    }

    override suspend fun awaitTurnBoundary() {
        isTurnIdle.first { it }
    }

    override fun openAudio(
        onFailure: (CallFailure) -> Unit,
        onInterrupted: () -> Unit,
        onMicrophoneSilenced: (Boolean) -> Unit
    ): MutableStateFlow<Float> {
        this.onInterrupted = onInterrupted
        this.onMicrophoneSilenced = onMicrophoneSilenced
        isAudioOpen = true
        onOpenAudio()
        check(!shouldFailAudioOpen)
        return MutableStateFlow(0f)
    }

    override fun startPlayback(
        scope: CoroutineScope,
        isMediaCurrent: () -> Boolean,
        onPlaybackChanged: (Boolean) -> Unit
    ) {
        if (isMediaCurrent()) {
            playbackStarts++
            onPlayback = onPlaybackChanged
        }
    }

    fun emitPlayback(isPlaying: Boolean) {
        onPlayback?.invoke(isPlaying)
    }

    override fun enableDownlink(generation: Long, requiresIdleTurn: Boolean): CallFailure? {
        onEnableDownlink(generation)
        if (!hasConnection) return getConnectionFailure()
        if (requiresIdleTurn && !isTurnIdle.value) return CallFailure.TIMEOUT
        playbackGeneration = generation
        return null
    }

    override fun enqueuePlayback(chunk: ByteArray): Boolean {
        if (!isAudioOpen) return false
        playbackChunks++
        return true
    }

    override fun enableUplink(scope: CoroutineScope, isMediaCurrent: () -> Boolean) {
        onStartCapture()
        isUplinkBlocked = false
        isUplinkCurrent = isMediaCurrent
        val files = audioFiles
        if (activityType != CallActivityType.FREE_PRACTICE && files != null && recorder == null) {
            val audioId = files.createAudioId()
            recordingAudioId = audioId
            recorder = files.openRecorder(audioId)
        }
        recorder?.resumeCapture()
    }

    override fun suspendUplink() {
        isUplinkCurrent = null
        recorder?.pauseCapture()
    }

    override fun blockUplink() {
        isUplinkBlocked = true
        recorder?.pauseCapture()
    }

    override fun finishAudioInput() = Unit

    override fun suspendMedia() {
        suspendUplink()
        playbackGeneration = null
    }

    override fun closeAudio() {
        if (isAudioOpen) audioCloseCount++
        isAudioOpen = false
        recorder?.pauseCapture()
    }

    override fun close() {
        closeCount++
        hasConnection = false
        suspendMedia()
        closeAudio()
        check(!shouldFailClose)
    }

    fun acknowledgeSetup() {
        onEvent?.invoke(GeminiLiveEvent.SetupComplete)
    }

    fun silenceMicrophone(isSilenced: Boolean) {
        isMicrophoneBlocked = isSilenced
        onMicrophoneSilenced?.invoke(isSilenced)
    }

    fun emitResumptionHandle(handle: String) {
        onEvent?.invoke(GeminiLiveEvent.ResumptionUpdate(handle = handle, isResumable = true))
    }

    fun interruptAudio() {
        onInterrupted?.invoke()
    }

    fun captureFailureCallback(): (CallFailure) -> Unit {
        val callback = onFailure
        return { failure -> callback?.invoke(failure) }
    }

    fun emitFailure(failure: CallFailure) {
        onFailure?.invoke(failure)
    }

    fun disconnect(failure: CallFailure) {
        hasConnection = false
        terminalFailure = failure
        emitFailure(failure)
    }

    fun emitSpeechActivity(isSpeaking: Boolean) {
        onEvent?.invoke(GeminiLiveEvent.SpeechActivity(isSpeaking, playbackGeneration))
    }

    fun emitInputTranscription(text: String, isFinished: Boolean = false) {
        onEvent?.invoke(GeminiLiveEvent.InputTranscription(text, isFinished))
    }

    fun emitOutputTranscription(text: String, generation: Long? = playbackGeneration) {
        onEvent?.invoke(
            GeminiLiveEvent.OutputTranscription(text = text, isFinished = false, playbackGeneration = generation)
        )
    }

    fun emitInterrupted() {
        onEvent?.invoke(GeminiLiveEvent.Interrupted(playbackGeneration))
    }

    fun emitTurnComplete() {
        onEvent?.invoke(
            GeminiLiveEvent.Content(
                audio = emptyList(),
                playbackGeneration = playbackGeneration,
                hasModelTurn = false,
                isTurnFinished = true,
                isWaitingForInput = false
            )
        )
    }

    fun emitAudio(generation: Long?) {
        onEvent?.invoke(
            GeminiLiveEvent.Content(
                audio = listOf(ByteArray(2)),
                playbackGeneration = generation,
                hasModelTurn = true,
                isTurnFinished = false,
                isWaitingForInput = false
            )
        )
    }
}

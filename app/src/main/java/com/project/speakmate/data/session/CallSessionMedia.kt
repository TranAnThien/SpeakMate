package com.project.speakmate.data.session

import com.project.speakmate.data.remote.ai.GeminiLiveEvent
import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.CallOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

interface CallSessionMedia {
    val assessmentAudioId: String?
    val assessmentAudioDurationMillis: Long?
    fun configureAssessmentRecording(activityType: CallActivityType, onLimitReached: () -> Unit)
    fun finishAssessmentRecording(outcome: CallOutcome)
    fun hasMicrophonePermission(): Boolean
    fun isMicrophoneSilenced(): Boolean
    fun connect(systemPrompt: String, onEvent: (GeminiLiveEvent) -> Unit, onFailure: (CallFailure) -> Unit)
    fun reconnect(
        systemPrompt: String,
        resumptionHandle: String,
        onEvent: (GeminiLiveEvent) -> Unit,
        onFailure: (CallFailure) -> Unit
    )
    fun getConnectionFailure(): CallFailure?
    fun sendText(text: String): Boolean
    suspend fun awaitTurnBoundary()
    fun openAudio(
        onFailure: (CallFailure) -> Unit,
        onInterrupted: () -> Unit,
        onMicrophoneSilenced: (Boolean) -> Unit
    ): StateFlow<Float>
    fun startPlayback(scope: CoroutineScope, isMediaCurrent: () -> Boolean, onPlaybackChanged: (Boolean) -> Unit)
    fun enableDownlink(generation: Long, requiresIdleTurn: Boolean): CallFailure?
    fun enqueuePlayback(chunk: ByteArray): Boolean
    fun markPlaybackTurn()
    fun clearPlayback(): Float
    fun setPlaybackPaused(isPaused: Boolean)
    fun speakPronunciation(text: String, onStarted: () -> Unit, onFinished: (Boolean) -> Unit)
    fun stopPronunciation()
    fun enableUplink(scope: CoroutineScope, isMediaCurrent: () -> Boolean)
    fun suspendUplink()
    fun blockUplink()
    fun finishAudioInput()
    fun suspendMedia()
    fun closeAudio()
    fun close()
}

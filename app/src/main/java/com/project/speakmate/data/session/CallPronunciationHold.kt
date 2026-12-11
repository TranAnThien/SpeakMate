package com.project.speakmate.data.session

import com.project.speakmate.utils.AppConstant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class CallPronunciationHold {
    private var job: Job? = null
    private var revision = 0L

    var isPronouncing = false
        private set

    var isCallAudioHeld = false
        private set

    fun play(
        scope: CoroutineScope,
        media: CallSessionMedia,
        text: String,
        dispatch: (() -> Unit) -> Unit,
        onStarted: () -> Unit,
        onFinished: (Boolean) -> Unit
    ) {
        val currentRevision = ++revision
        isPronouncing = true
        job?.cancel()
        job =
            scope.launch {
                delay(AppConstant.PRONUNCIATION_START_TIMEOUT_MILLIS)
                dispatch {
                    if (revision == currentRevision && job != null) {
                        cancel()
                        try {
                            media.stopPronunciation()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                        }
                        onFinished(false)
                    }
                }
            }
        try {
            media.speakPronunciation(
                text,
                onStarted = {
                    dispatch {
                        if (revision == currentRevision && isPronouncing) {
                            job?.cancel()
                            job = null
                            onStarted()
                        }
                    }
                }
            ) { isSuccess ->
                dispatch {
                    if (revision == currentRevision) {
                        cancel()
                        onFinished(isSuccess)
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            cancel()
            throw cancelled
        } catch (_: Exception) {
            cancel()
            onFinished(false)
        }
    }

    fun beginHold() {
        isCallAudioHeld = true
    }

    fun releaseHold(): Boolean {
        if (!isCallAudioHeld) return false
        isCallAudioHeld = false
        return true
    }

    fun cancel(): Boolean {
        job?.cancel()
        job = null
        if (!isPronouncing && !isCallAudioHeld) return false
        revision++
        isPronouncing = false
        return true
    }
}

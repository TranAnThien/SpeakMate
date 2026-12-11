package com.project.speakmate.data.session

import com.project.speakmate.utils.AppConstant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CallPronunciationHoldTest {
    @Test
    fun startedAndFinishedCallbacksWaitForTheCommandQueueAndStartedCancelsTimeout() = runTest {
        val media = FakeCallSessionMedia().apply { shouldDelayPronunciationStart = true }
        val hold = CallPronunciationHold()
        val commands = mutableListOf<() -> Unit>()
        var starts = 0
        val results = mutableListOf<Boolean>()
        hold.play(
            scope = backgroundScope,
            media = media,
            text = "coffee",
            dispatch = { commands += it },
            onStarted = { starts++ },
            onFinished = { results += it }
        )
        runCurrent()
        assertTrue(hold.isPronouncing)
        media.startPronunciation()
        assertEquals(0, starts)
        commands.removeAt(0).invoke()
        assertEquals(1, starts)
        advanceTimeBy(AppConstant.PRONUNCIATION_START_TIMEOUT_MILLIS)
        runCurrent()
        assertTrue(commands.isEmpty())
        assertEquals(0, media.pronunciationStops)
        media.finishPronunciation(isSuccess = true)
        assertTrue(results.isEmpty())
        commands.removeAt(0).invoke()
        assertEquals(listOf(true), results)
        assertFalse(hold.isPronouncing)
    }

    @Test
    fun replacedRevisionRejectsQueuedTimeoutAndLateMediaCallbacks() = runTest {
        val media = FakeCallSessionMedia().apply { shouldDelayPronunciationStart = true }
        val hold = CallPronunciationHold()
        val commands = mutableListOf<() -> Unit>()
        var callbacks = 0
        hold.play(
            scope = backgroundScope,
            media = media,
            text = "coffee",
            dispatch = { commands += it },
            onStarted = { callbacks++ },
            onFinished = { callbacks++ }
        )
        runCurrent()
        advanceTimeBy(AppConstant.PRONUNCIATION_START_TIMEOUT_MILLIS)
        runCurrent()
        assertTrue(hold.cancel())
        assertFalse(hold.cancel())
        media.startPronunciation()
        media.finishPronunciation(isSuccess = true)
        assertEquals(3, commands.size)
        commands.forEach { it() }
        assertEquals(0, callbacks)
        assertEquals(0, media.pronunciationStops)
    }

    @Test
    fun timeoutRunsOnlyWhileLoadingAndStopsPronunciation() = runTest {
        val media = FakeCallSessionMedia().apply { shouldDelayPronunciationStart = true }
        val hold = CallPronunciationHold()
        val commands = mutableListOf<() -> Unit>()
        val results = mutableListOf<Boolean>()
        hold.play(
            scope = backgroundScope,
            media = media,
            text = "coffee",
            dispatch = { commands += it },
            onStarted = {},
            onFinished = { results += it }
        )
        runCurrent()
        advanceTimeBy(AppConstant.PRONUNCIATION_START_TIMEOUT_MILLIS)
        runCurrent()
        assertTrue(results.isEmpty())
        commands.single().invoke()
        assertEquals(listOf(false), results)
        assertEquals(1, media.pronunciationStops)
        assertFalse(hold.isPronouncing)
    }

    @Test
    fun holdTracksAudioHoldAndIsRepeatSafeToRelease() {
        val hold = CallPronunciationHold()
        assertFalse(hold.isCallAudioHeld)
        assertFalse(hold.releaseHold())
        hold.beginHold()
        assertTrue(hold.isCallAudioHeld)
        assertTrue(hold.releaseHold())
        assertFalse(hold.isCallAudioHeld)
        assertFalse(hold.releaseHold())
    }
}

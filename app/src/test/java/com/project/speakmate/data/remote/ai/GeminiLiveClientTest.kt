package com.project.speakmate.data.remote.ai

import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.test.TestFixtures
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiLiveClientTest {
    companion object {
        private const val BACKLOG_LIMIT_BYTES = 16_384L
        private const val FRAME_LIMIT_BYTES = 524_288
        private const val START_SIGNAL = "[SESSION_START]"
        private const val SILENCE_REMINDER = "[USER_SILENT] Speak now in English only."
        private const val TURN_COMPLETE = """{"serverContent":{"turnComplete":true}}"""
        private const val MODEL_TURN = """{"serverContent":{"modelTurn":{"parts":[]}}}"""
    }

    private val socket = mockk<WebSocket>(relaxed = true)
    private val httpClient = mockk<OkHttpClient>()
    private val listener = slot<WebSocketListener>()
    private val request = slot<Request>()
    private val sent = mutableListOf<String>()
    private val failures = mutableListOf<CallFailure>()
    private val events = mutableListOf<GeminiLiveEvent>()
    private val systemPrompt = "Act as a barista"
    private val client = GeminiLiveClient(httpClient, TestFixtures.SYNTHETIC_API_KEY, events::add, failures::add)

    init {
        every { httpClient.newWebSocket(capture(request), capture(listener)) } returns socket
        every { socket.queueSize() } returns 0L
        every { socket.send(any<String>()) } answers { sent.add(firstArg()); true }
    }

    @Test
    fun opensSocketWithSetupAndEncodedCredentialWithoutNetworkAccess() {
        open()
        assertEquals(TestFixtures.SYNTHETIC_API_KEY, request.captured.url.queryParameter("key"))
        assertEquals(1, sent.size)
        assertTrue(JSONObject(sent.single()).has("setup"))
        assertNull(client.getConnectionFailure())
    }

    @Test
    fun blankConfigurationNeverCreatesSocket() {
        GeminiLiveClient(httpClient, "", events::add, failures::add).connect(systemPrompt)
        assertEquals(listOf(CallFailure.CONFIGURATION), failures)
        verify(exactly = 0) { httpClient.newWebSocket(any(), any()) }
    }

    @Test
    fun textUsesRealtimeInputWithoutCreatingAnAudioStreamOrOverlappingTurns() {
        open()
        assertFalse(client.sendText(START_SIGNAL))
        assertEquals(1, sent.size)
        assertNull(client.enableDownlink(generation = 1L, requiresIdleTurn = false))
        assertTrue(client.sendText(START_SIGNAL))
        assertTrue(client.isTurnPending.value)
        assertFalse(client.sendText(START_SIGNAL))
        client.finishAudioInput()
        assertEquals(2, sent.size)
        assertEquals(START_SIGNAL, JSONObject(sent.last()).getJSONObject("realtimeInput").getString("text"))
        listener.captured.onMessage(socket, "{\"serverContent\":{\"turnComplete\":true}}")
        assertFalse(client.isTurnPending.value)
        client.suspendMedia()
        client.sendText(START_SIGNAL)
        assertEquals(2, sent.size)
    }

    @Test
    fun audibleNoiseWithoutVoiceActivityDoesNotBlockSilenceReminder() {
        open()
        val generation = checkNotNull(client.enableAudio())
        assertNull(client.enableDownlink(generation, requiresIdleTurn = false))
        assertTrue(client.sendText(START_SIGNAL))
        listener.captured.onMessage(socket, MODEL_TURN)
        assertTrue(client.sendAudio(generation = generation, audio = byteArrayOf(1, 2), hasAudibleInput = true))
        listener.captured.onMessage(socket, TURN_COMPLETE)
        assertTrue(client.sendAudio(generation = generation, audio = byteArrayOf(1, 2), hasAudibleInput = true))
        assertTrue(client.sendAudio(generation = generation, audio = byteArrayOf(0, 0), hasAudibleInput = false))
        assertTrue(client.isTurnPending.value)
        assertTrue(client.sendText(SILENCE_REMINDER))
        assertEquals(SILENCE_REMINDER, JSONObject(sent.last()).getJSONObject("realtimeInput").getString("text"))
        assertFalse(client.sendText(SILENCE_REMINDER))
        listener.captured.onMessage(socket, TURN_COMPLETE)
        assertFalse(client.isTurnPending.value)
    }

    @Test
    fun confirmedSpeechAndAnUnfinishedAnswerStillBlockReminders() {
        open()
        assertNull(client.enableDownlink(generation = 1L, requiresIdleTurn = false))
        listener.captured.onMessage(socket, """{"voiceActivity":{"type":"ACTIVITY_START"}}""")
        assertFalse(client.sendText(SILENCE_REMINDER))
        listener.captured.onMessage(socket, """{"voiceActivity":{"type":"ACTIVITY_END"}}""")
        assertFalse(client.sendText(SILENCE_REMINDER))
        listener.captured.onMessage(socket, MODEL_TURN)
        assertFalse(client.sendText(SILENCE_REMINDER))
        listener.captured.onMessage(socket, TURN_COMPLETE)
        assertTrue(client.sendText(SILENCE_REMINDER))
    }

    @Test
    fun rejectedTextReportsNetworkFailureOnce() {
        open()
        assertNull(client.enableDownlink(generation = 1L, requiresIdleTurn = false))
        every { socket.send(any<String>()) } returns false
        assertFalse(client.sendText(START_SIGNAL))
        assertFalse(client.sendText(START_SIGNAL))
        assertEquals(listOf(CallFailure.NETWORK), failures)
    }

    @Test
    fun uplinkRejectsOldGenerationAfterMuteAndResume() {
        open()
        val old = checkNotNull(client.enableAudio())
        assertEquals(old, client.enableAudio())
        client.suspendAudio()
        assertFalse(client.sendAudio(old, byteArrayOf(0, 0), true))
        val current = checkNotNull(client.enableAudio())
        assertNotEquals(old, current)
        assertFalse(client.sendAudio(old, byteArrayOf(0, 0), true))
        assertTrue(client.sendAudio(current, byteArrayOf(1, 2), true))
        assertTrue(failures.isEmpty())
        val audio = JSONObject(sent.last()).getJSONObject("realtimeInput").getJSONObject("audio")
        assertEquals("audio/pcm;rate=16000", audio.getString("mimeType"))
        assertEquals("AQI=", audio.getString("data"))
    }

    @Test
    fun downlinkEventsUseTheActiveGenerationAndSuspendClearsIt() {
        open()
        val first = checkNotNull(client.enableAudio())
        assertNull(client.enableDownlink(first, false))
        val frame = "{\"serverContent\":{\"modelTurn\":{\"parts\":[{\"inlineData\":{\"mimeType\":\"audio/pcm;rate=24000\",\"data\":\"AAA=\"}}]}}}"
        listener.captured.onMessage(socket, frame)
        client.suspendMedia()
        listener.captured.onMessage(socket, frame)
        val resumed = checkNotNull(client.enableAudio())
        assertNotEquals(first, resumed)
        assertNull(client.enableDownlink(resumed, false))
        listener.captured.onMessage(socket, frame)
        assertEquals(listOf(first, null, resumed), events.filterIsInstance<GeminiLiveEvent.Content>().map { it.playbackGeneration })
        assertTrue(failures.isEmpty())
    }

    @Test
    fun closingTwiceRejectsLateOpenMessagesFailuresAndAudio() {
        open()
        val generation = checkNotNull(client.enableAudio())
        client.close()
        client.close()
        listener.captured.onOpen(socket, mockk<Response>())
        listener.captured.onMessage(socket, "{\"setupComplete\":{}}")
        listener.captured.onFailure(socket, IOException(), null)
        assertFalse(client.sendAudio(generation, byteArrayOf(0, 0), true))
        assertTrue(events.isEmpty())
        assertTrue(failures.isEmpty())
    }

    @Test
    fun pendingTurnBlocksDownlinkUntilInputHasBeenConsumed() {
        open()
        val generation = checkNotNull(client.enableAudio())
        client.sendAudio(generation, byteArrayOf(0, 0), true)
        assertTrue(client.isTurnPending.value)
        assertEquals(CallFailure.TIMEOUT, client.enableDownlink(generation, true))
        listener.captured.onMessage(socket, "{\"serverContent\":{\"turnComplete\":true}}")
        assertFalse(client.isTurnPending.value)
        assertNull(client.enableDownlink(generation, true))
    }

    @Test
    fun inputDuringAiTurnRemainsPendingAfterThatTurnCompletes() {
        open()
        val generation = checkNotNull(client.enableAudio())
        client.enableDownlink(generation, false)
        listener.captured.onMessage(socket, "{\"serverContent\":{\"modelTurn\":{\"parts\":[]}}}")
        client.sendAudio(generation, byteArrayOf(0, 0), true)
        listener.captured.onMessage(socket, "{\"serverContent\":{\"turnComplete\":true}}")
        assertTrue(client.isTurnPending.value)
    }

    @Test
    fun audioInputEndIsSentOnceAndOnlyAfterMicrophoneAudio() {
        open()
        client.finishAudioInput()
        assertEquals(1, sent.size)
        val generation = checkNotNull(client.enableAudio())
        client.sendAudio(generation, byteArrayOf(0, 0), false)
        assertFalse(client.isTurnPending.value)
        client.finishAudioInput()
        client.finishAudioInput()
        assertEquals(3, sent.size)
        assertTrue(JSONObject(sent.last()).getJSONObject("realtimeInput").getBoolean("audioStreamEnd"))
    }

    @Test
    fun setupFrameSucceedsEvenWhenLargerThanBacklogLimit() {
        val longPrompt = "a".repeat(BACKLOG_LIMIT_BYTES.toInt() + 1_024)
        every { socket.queueSize() } returns BACKLOG_LIMIT_BYTES
        client.connect(longPrompt)
        listener.captured.onOpen(socket, mockk<Response>())

        assertEquals(1, sent.size)
        assertTrue(JSONObject(sent.single()).has("setup"))
        assertTrue(failures.isEmpty())
    }

    @Test
    fun briefUplinkBacklogDropsChunksAndRecoversWhenQueueClears() {
        open()
        val generation = checkNotNull(client.enableAudio())
        every { socket.queueSize() } returns BACKLOG_LIMIT_BYTES
        repeat(4) {
            assertFalse(client.sendAudio(generation, byteArrayOf(0, 0), true))
        }
        assertTrue(failures.isEmpty())
        verify(exactly = 0) { socket.cancel() }

        every { socket.queueSize() } returns 0L
        assertTrue(client.sendAudio(generation, byteArrayOf(1, 2), true))
        assertTrue(failures.isEmpty())

        every { socket.queueSize() } returns BACKLOG_LIMIT_BYTES
        repeat(4) {
            assertFalse(client.sendAudio(generation, byteArrayOf(0, 0), true))
        }
        assertTrue(failures.isEmpty())
    }

    @Test
    fun uplinkBacklogClosesTransportAndReportsOnlyOnce() {
        open()
        every { socket.queueSize() } returns BACKLOG_LIMIT_BYTES
        val generation = checkNotNull(client.enableAudio())
        repeat(4) {
            assertFalse(client.sendAudio(generation, byteArrayOf(0, 0), true))
        }
        assertTrue(failures.isEmpty())
        assertFalse(client.sendAudio(generation, byteArrayOf(0, 0), true))
        listener.captured.onFailure(socket, IOException(), null)
        assertEquals(listOf(CallFailure.NETWORK), failures)
        verify(exactly = 1) { socket.cancel() }
    }

    @Test
    fun malformedAndOversizedFramesFailWithoutEmittingPartialEvents() {
        listOf("{", " ".repeat(FRAME_LIMIT_BYTES + 1)).forEach { frame ->
            val received = mutableListOf<GeminiLiveEvent>()
            val failed = mutableListOf<CallFailure>()
            val current = GeminiLiveClient(httpClient, TestFixtures.SYNTHETIC_API_KEY, received::add, failed::add)
            current.connect(systemPrompt)
            listener.captured.onOpen(socket, mockk<Response>())
            listener.captured.onMessage(socket, frame)
            assertEquals(listOf(CallFailure.PROTOCOL), failed)
            assertTrue(received.isEmpty())
        }
    }

    @Test
    fun providerErrorUsesFailureClassificationAndSuppressesLaterCallbacks() {
        open()
        listener.captured.onMessage(socket, "{\"error\":{\"code\":429,\"status\":\"RESOURCE_EXHAUSTED\"}}")
        listener.captured.onFailure(socket, IOException(), null)
        assertEquals(listOf(CallFailure.QUOTA), failures)
        assertEquals(CallFailure.QUOTA, client.getConnectionFailure())
    }

    private fun open() {
        client.connect(systemPrompt)
        listener.captured.onOpen(socket, mockk<Response>())
    }
}

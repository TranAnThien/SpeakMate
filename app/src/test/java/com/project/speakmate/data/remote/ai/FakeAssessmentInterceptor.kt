package com.project.speakmate.data.remote.ai

import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

class FakeAssessmentInterceptor : Interceptor {
    companion object {
        private const val WAIT_SECONDS = 5L
        private const val UPLOAD_SESSION_URL = "https://upload.invalid/session"
        private const val UPLOADED_FILE_NAME = "files/fake-audio"
        private const val UPLOADED_FILE_URI = "https://generativelanguage.googleapis.com/v1beta/files/fake-audio"
        private const val UPLOAD_PATH = "/upload/v1beta/files"
        private const val FILES_PATH_PREFIX = "/v1beta/files/"
    }

    val calls = AtomicInteger()
    var statusCodes: List<Int> = listOf(200)
    var responseBody = SpeakingEvaluationTestFixtures.getInteractionResponse()
    var connectionFailures = 0
    var lastRequest: Request? = null
    var requestJson: String? = null
    var shouldWaitForCancellation = false
    var callTimeoutNanos = 0L
    val fileUploads = AtomicInteger()
    val fileDeletes = AtomicInteger()
    var uploadedFileBytes = 0L
    val started = CountDownLatch(1)
    val cancelled = CountDownLatch(1)
    private val cancelRequested = CountDownLatch(1)
    val eventListener: EventListener =
        object : EventListener() {
            override fun canceled(call: Call) {
                cancelRequested.countDown()
            }
        }

    override fun intercept(chain: Interceptor.Chain): Response {
        respondToFileRequest(chain)?.let { return it }
        val index = calls.getAndIncrement()
        lastRequest = chain.request()
        callTimeoutNanos = chain.call().timeout().timeoutNanos()
        val buffer = Buffer()
        chain.request().body?.writeTo(buffer)
        requestJson = buffer.readUtf8()
        started.countDown()
        if (shouldWaitForCancellation) {
            if (!chain.call().isCanceled()) {
                cancelRequested.await(WAIT_SECONDS, TimeUnit.SECONDS)
            }
            if (chain.call().isCanceled()) cancelled.countDown()
            throw IOException()
        }
        if (index < connectionFailures) throw IOException()
        val statusCode = statusCodes[index.coerceAtMost(statusCodes.lastIndex)]
        return Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(statusCode).message("")
            .header("Location", "https://redirect.invalid/")
            .body(responseBody.toResponseBody("application/json".toMediaType())).build()
    }

    private fun respondToFileRequest(chain: Interceptor.Chain): Response? {
        val request = chain.request()
        val body = when {
            request.url.encodedPath == UPLOAD_PATH -> "{}"
            request.url.host == "upload.invalid" -> {
                fileUploads.incrementAndGet()
                uploadedFileBytes = request.body?.contentLength() ?: 0L
                """{"file":{"name":"$UPLOADED_FILE_NAME","uri":"$UPLOADED_FILE_URI","state":"ACTIVE"}}"""
            }
            request.url.encodedPath.startsWith(FILES_PATH_PREFIX) && request.method == "DELETE" -> {
                fileDeletes.incrementAndGet()
                "{}"
            }
            else -> return null
        }
        return Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("")
            .header("X-Goog-Upload-URL", UPLOAD_SESSION_URL)
            .body(body.toResponseBody("application/json".toMediaType())).build()
    }
}

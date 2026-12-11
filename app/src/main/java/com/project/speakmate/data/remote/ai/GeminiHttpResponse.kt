package com.project.speakmate.data.remote.ai

import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

data class GeminiHttpResponse(
    val statusCode: Int,
    val body: String?
) {
    companion object {
        const val RETRY_AFTER_HEADER = "Retry-After"
    }
}

suspend fun OkHttpClient.awaitGeminiResponse(request: Request): GeminiHttpResponse =
    suspendCancellableCoroutine { continuation ->
        val call = newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) continuation.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    try {
                        val bodyText = it.body?.string()
                        if (!it.isSuccessful) {
                            throw GeminiHttpException(
                                statusCode = it.code,
                                errorBody = bodyText,
                                retryAfterHeader = it.header(GeminiHttpResponse.RETRY_AFTER_HEADER)
                            )
                        }
                        val result = GeminiHttpResponse(
                            statusCode = it.code,
                            body = bodyText
                        )
                        if (continuation.isActive) continuation.resume(result)
                    } catch (failure: Exception) {
                        if (continuation.isActive) continuation.resumeWithException(failure)
                    }
                }
            }
        })
    }

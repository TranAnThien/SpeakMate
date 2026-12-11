package com.project.speakmate.data.remote.dictionary

import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

class DictionaryClient @Inject constructor(private val httpClient: OkHttpClient) {
    companion object {
        private const val HEADER_USER_AGENT = "User-Agent"
        private const val USER_AGENT_VALUE = "SpeakMate-App"
    }

    suspend fun fetchJson(url: String): String? =
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url(url).header(HEADER_USER_AGENT, USER_AGENT_VALUE).build()
            val call = httpClient.newCall(request)
            suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(
                    object : Callback {
                        override fun onFailure(call: Call, e: IOException) {
                            if (continuation.isActive) continuation.resumeWithException(e)
                        }

                        override fun onResponse(call: Call, response: Response) {
                            try {
                                val body =
                                    response.use { current ->
                                        if (!current.isSuccessful) null else current.body?.string()
                                    }
                                if (continuation.isActive) continuation.resume(body)
                            } catch (failure: Exception) {
                                if (continuation.isActive) continuation.resumeWithException(failure)
                            }
                        }
                    }
                )
            }
        }
}

package com.project.speakmate.data.remote.ai

import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONException
import org.json.JSONObject

class GeminiFileClient(
    private val client: OkHttpClient,
    private val fileStatePollDelayMillis: Long
) {
    companion object {
        private const val MAX_STATE_POLLS = 60
        private const val DISPLAY_NAME_PREFIX = "speakmate-assessment-"
    }

    class UploadFailure(val statusCode: Int, val errorBody: String?) : IOException()

    private class HttpResult(val statusCode: Int, val body: String, val uploadUrl: String?)

    suspend fun upload(apiKey: String, bytes: ByteArray, mimeType: String): GeminiUploadedFile {
        val metadata = JSONObject()
            .put(
                GeminiWireField.FILE,
                JSONObject().put(GeminiWireField.DISPLAY_NAME, DISPLAY_NAME_PREFIX + System.currentTimeMillis())
            )
            .toString()
        val startRequest = Request.Builder()
            .url(GeminiConfig.UPLOAD_ENDPOINT)
            .header(GeminiWireField.API_KEY_HEADER, apiKey)
            .header(GeminiWireField.UPLOAD_PROTOCOL_HEADER, GeminiWireField.RESUMABLE)
            .header(GeminiWireField.UPLOAD_COMMAND_HEADER, GeminiWireField.UPLOAD_COMMAND_START)
            .header(GeminiWireField.UPLOAD_CONTENT_LENGTH_HEADER, bytes.size.toString())
            .header(GeminiWireField.UPLOAD_CONTENT_TYPE_HEADER, mimeType)
            .post(metadata.toRequestBody(GeminiWireField.JSON_MIME_TYPE.toMediaType()))
            .build()
        val uploadUrl = execute(startRequest).uploadUrl ?: throw UploadFailure(statusCode = -1, errorBody = null)
        val uploadRequest = Request.Builder()
            .url(uploadUrl)
            .header(GeminiWireField.API_KEY_HEADER, apiKey)
            .header(GeminiWireField.UPLOAD_OFFSET_HEADER, "0")
            .header(GeminiWireField.UPLOAD_COMMAND_HEADER, GeminiWireField.UPLOAD_COMMAND_UPLOAD_FINALIZE)
            .post(bytes.toRequestBody(mimeType.toMediaType()))
            .build()
        val file = JSONObject(execute(uploadRequest).body).getJSONObject(GeminiWireField.FILE)
        val uploaded = GeminiUploadedFile(
            name = file.getString(GeminiWireField.NAME),
            uri = file.getString(GeminiWireField.URI)
        )
        awaitActive(apiKey, uploaded, file.optString(GeminiWireField.STATE))
        return uploaded
    }

    suspend fun delete(apiKey: String, file: GeminiUploadedFile) {
        val request = Request.Builder()
            .url(GeminiConfig.API_BASE_URL + file.name)
            .header(GeminiWireField.API_KEY_HEADER, apiKey)
            .delete()
            .build()
        execute(request)
    }

    private suspend fun awaitActive(apiKey: String, file: GeminiUploadedFile, initialState: String) {
        var state = initialState
        repeat(MAX_STATE_POLLS) {
            when (state) {
                GeminiWireField.ACTIVE -> return
                GeminiWireField.FILE_STATE_FAILED -> throw UploadFailure(statusCode = -1, errorBody = state)
            }
            delay(fileStatePollDelayMillis)
            val request = Request.Builder()
                .url(GeminiConfig.API_BASE_URL + file.name)
                .header(GeminiWireField.API_KEY_HEADER, apiKey)
                .get()
                .build()
            state = JSONObject(execute(request).body).optString(GeminiWireField.STATE)
        }
        if (state != GeminiWireField.ACTIVE) throw UploadFailure(statusCode = -1, errorBody = state)
    }

    private suspend fun execute(request: Request): HttpResult = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) continuation.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    try {
                        val bodyText = it.body?.string().orEmpty()
                        if (!it.isSuccessful) throw UploadFailure(statusCode = it.code, errorBody = bodyText)
                        val result = HttpResult(
                            statusCode = it.code,
                            body = bodyText,
                            uploadUrl = it.header(GeminiWireField.UPLOAD_URL_HEADER)
                        )
                        if (continuation.isActive) continuation.resume(result)
                    } catch (failure: Exception) {
                        if (continuation.isActive) continuation.resumeWithException(failure)
                    }
                }
            }
        })
    }
}

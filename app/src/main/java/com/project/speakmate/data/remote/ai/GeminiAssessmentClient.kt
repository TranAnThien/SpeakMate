package com.project.speakmate.data.remote.ai

import com.project.speakmate.data.dto.SpeakingEvaluationResponse
import com.project.speakmate.domain.model.AssessmentEvidence
import com.project.speakmate.domain.model.SpeakingEvaluation
import com.project.speakmate.utils.AppConstant
import java.io.IOException
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class GeminiAssessmentClient @Inject constructor(
    httpClient: OkHttpClient,
    @param:Named(AppConstant.GEMINI_API_KEY) apiKey: String,
    @param:Named(AppConstant.GEMINI_API_KEYS) fallbackKeys: List<String>
) {
    private val apiKeys: List<String> = (listOf(apiKey) + fallbackKeys)
        .flatMap { it.split(',') }
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinct()

    constructor(
        httpClient: OkHttpClient,
        apiKey: String
    ) : this(
        httpClient = httpClient,
        apiKey = apiKey,
        fallbackKeys = emptyList()
    )

    companion object {
        private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions"
        private val MODELS = listOf("gemini-3.8-flash", "gemini-3.5-flash-lite")
        private const val CONNECT_TIMEOUT_SECONDS = 30L
        private const val WRITE_TIMEOUT_SECONDS = 60L
        private const val CALL_TIMEOUT_SECONDS = 120L
        private const val MAX_ATTEMPTS = 2
        private const val MAX_MULTI_KEY_ATTEMPTS = 6
        private const val RETRY_DELAY_MILLIS = 1_000L
        private const val DEFAULT_RATE_LIMIT_COOLDOWN_MILLIS = 60_000L
        private const val MAX_RATE_LIMIT_COOLDOWN_MILLIS = 86_400_000L
        private const val MAX_INLINE_REQUEST_BYTES = 20_000_000
        private const val UNAUTHORIZED = 401
        private const val FORBIDDEN = 403
        private const val SERVER_ERROR_START = 500
        private const val SERVER_ERROR_END = 599
        private val RETRY_IN_REGEX = Regex(
            """retry\s+in\s+(?:(\d+)h)?(?:(\d+)m)?(\d+(?:\.\d+)?)s""",
            RegexOption.IGNORE_CASE,
        )
    }

    private class HttpFailure(val statusCode: Int, val retryDelayMillis: Long? = null) : IOException()

    private val rateLimitedUntilMillis = ConcurrentHashMap<String, Long>()
    private val invalidKeys = ConcurrentHashMap.newKeySet<String>()

    private val client = httpClient.newBuilder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false).followRedirects(false).followSslRedirects(false).build()

    suspend fun evaluate(evidence: AssessmentEvidence, wav: ByteArray): SpeakingEvaluation = withContext(Dispatchers.IO) {
        require(apiKeys.isNotEmpty())
        require(wav.size <= MAX_INLINE_REQUEST_BYTES)
        val input = JSONArray().put(JSONObject().put(GeminiWireField.TYPE, GeminiWireField.TEXT).put(GeminiWireField.TEXT, AssessmentPrompt.create(evidence)))
            .put(JSONObject().put(GeminiWireField.TYPE, GeminiWireField.AUDIO).put(GeminiWireField.INTERACTIONS_MIME_TYPE, GeminiWireField.WAV_MIME_TYPE).put(GeminiWireField.DATA, Base64.getEncoder().encodeToString(wav)))
        val format = JSONObject().put(GeminiWireField.TYPE, GeminiWireField.TEXT).put(GeminiWireField.INTERACTIONS_MIME_TYPE, GeminiWireField.JSON_MIME_TYPE)
            .put(GeminiWireField.SCHEMA, SpeakingEvaluationResponse.createSchema(evidence.requiredActions.map { it.requiredActionId }))
        val failedCandidatesInCall = mutableSetOf<Pair<String, String>>()
        val maxAttempts = if (apiKeys.size > 1) {
            (MODELS.size * apiKeys.size).coerceIn(MAX_ATTEMPTS, MAX_MULTI_KEY_ATTEMPTS)
        } else {
            MAX_ATTEMPTS
        }
        for (attempt in 0 until maxAttempts) {
            currentCoroutineContext().ensureActive()
            val (selectedKey, modelId) = selectCandidate(failedCandidatesInCall)
            val body = JSONObject().put(GeminiWireField.MODEL, modelId).put(GeminiWireField.STORE, false).put(GeminiWireField.INPUT, input).put(GeminiWireField.RESPONSE_FORMAT, format)
                .toString().toByteArray(Charsets.UTF_8)
            require(body.size <= MAX_INLINE_REQUEST_BYTES)
            val request = Request.Builder().url(ENDPOINT).header(GeminiWireField.API_KEY_HEADER, selectedKey)
                .post(body.toRequestBody(GeminiWireField.JSON_MIME_TYPE.toMediaType())).build()
            try {
                val response = execute(request)
                return@withContext SpeakingEvaluationResponse(readOutput(response)).toDomain()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: IOException) {
                var rotatedToAnotherKey = false
                if (failure is HttpFailure) {
                    when (failure.statusCode) {
                        AppConstant.TOO_MANY_REQUESTS -> {
                            val cooldownMillis = failure.retryDelayMillis ?: DEFAULT_RATE_LIMIT_COOLDOWN_MILLIS
                            rateLimitedUntilMillis[candidateKey(selectedKey, modelId)] =
                                System.currentTimeMillis() + cooldownMillis
                            failedCandidatesInCall += selectedKey to modelId
                            rotatedToAnotherKey = apiKeys.size > 1
                        }
                        UNAUTHORIZED, FORBIDDEN -> {
                            invalidKeys += selectedKey
                            failedCandidatesInCall += selectedKey to modelId
                            rotatedToAnotherKey = apiKeys.any { it !in invalidKeys }
                        }
                        else -> failedCandidatesInCall += selectedKey to modelId
                    }
                } else {
                    failedCandidatesInCall += selectedKey to modelId
                }
                val isTransient = failure !is HttpFailure ||
                    failure.statusCode == AppConstant.TOO_MANY_REQUESTS ||
                    failure.statusCode in SERVER_ERROR_START..SERVER_ERROR_END ||
                    rotatedToAnotherKey
                if (!isTransient || attempt == maxAttempts - 1) throw failure
                if (!rotatedToAnotherKey) delay(RETRY_DELAY_MILLIS)
            }
        }
        throw IOException()
    }

    private fun selectCandidate(failedCandidatesInCall: Set<Pair<String, String>>): Pair<String, String> {
        val now = System.currentTimeMillis()
        val usableKeys = apiKeys.filter { it !in invalidKeys }.ifEmpty { apiKeys }
        val candidates = buildList {
            for (model in MODELS) {
                for (key in usableKeys) {
                    add(key to model)
                }
            }
        }
        val available = candidates.firstOrNull { (key, model) ->
            (key to model) !in failedCandidatesInCall &&
                (rateLimitedUntilMillis[candidateKey(key, model)] ?: 0L) <= now
        }
        if (available != null) return available
        return candidates
            .filter { it !in failedCandidatesInCall }
            .minByOrNull { (key, model) -> rateLimitedUntilMillis[candidateKey(key, model)] ?: 0L }
            ?: (usableKeys.last() to MODELS.last())
    }

    private fun candidateKey(apiKey: String, modelId: String): String = "$apiKey::$modelId"

    private suspend fun execute(request: Request): String = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(request)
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
                            val retryDelay = if (it.code == AppConstant.TOO_MANY_REQUESTS) {
                                parseRetryDelayMillis(it, bodyText)
                            } else {
                                null
                            }
                            throw HttpFailure(it.code, retryDelay)
                        }
                        val text = bodyText ?: throw JSONException(GeminiWireField.CONTENT)
                        if (continuation.isActive) continuation.resume(text)
                    } catch (failure: Exception) {
                        if (continuation.isActive) continuation.resumeWithException(failure)
                    }
                }
            }
        })
    }

    private fun parseRetryDelayMillis(response: Response, errorBody: String?): Long {
        val headerSeconds = response.header("Retry-After")?.trim()?.toLongOrNull()
        if (headerSeconds != null && headerSeconds > 0L) {
            return (headerSeconds * 1_000L).coerceIn(RETRY_DELAY_MILLIS, MAX_RATE_LIMIT_COOLDOWN_MILLIS)
        }
        val match = errorBody?.let { RETRY_IN_REGEX.find(it) }
        if (match != null) {
            val hours = match.groupValues[1].toLongOrNull() ?: 0L
            val minutes = match.groupValues[2].toLongOrNull() ?: 0L
            val seconds = match.groupValues[3].toDoubleOrNull() ?: 0.0
            val totalMillis = ((hours * 3600L + minutes * 60L) * 1000L) + (seconds * 1000.0).toLong()
            if (totalMillis > 0L) {
                return totalMillis.coerceIn(RETRY_DELAY_MILLIS, MAX_RATE_LIMIT_COOLDOWN_MILLIS)
            }
        }
        return DEFAULT_RATE_LIMIT_COOLDOWN_MILLIS
    }

    private fun readOutput(response: String): String {
        val json = JSONObject(response)
        if (json.getString(GeminiWireField.STATUS) != GeminiWireField.COMPLETED) throw JSONException(GeminiWireField.STATUS)
        val steps = json.getJSONArray(GeminiWireField.STEPS)
        val text = buildString {
            for (index in 0 until steps.length()) {
                val step = steps.getJSONObject(index)
                if (step.getString(GeminiWireField.TYPE) != GeminiWireField.MODEL_OUTPUT) continue
                val content = step.getJSONArray(GeminiWireField.CONTENT)
                for (part in 0 until content.length()) {
                    val item = content.getJSONObject(part)
                    if (item.getString(GeminiWireField.TYPE) == GeminiWireField.TEXT) append(item.getString(GeminiWireField.TEXT))
                }
            }
        }
        if (text.isEmpty()) throw JSONException(GeminiWireField.TEXT)
        return text
    }
}

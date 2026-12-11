package com.project.speakmate.data.remote.ai

import android.util.Log
import com.project.speakmate.BuildConfig
import com.project.speakmate.data.audio.AssessmentAudioRecorder
import com.project.speakmate.data.dto.SpeakingEvaluationResponse
import com.project.speakmate.domain.model.AssessmentEvidence
import com.project.speakmate.domain.model.SpeakingEvaluation
import com.project.speakmate.utils.AppConstant
import java.io.IOException
import java.util.Base64
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

@Singleton
class GeminiAssessmentClient(
    httpClient: OkHttpClient,
    apiKey: String,
    fallbackKeys: List<String> = emptyList(),
    private val retryDelaysMillis: List<Long> = DEFAULT_RETRY_DELAYS_MILLIS
) {
    companion object {
        private const val CONNECT_TIMEOUT_SECONDS = 30L
        private const val WRITE_TIMEOUT_SECONDS = 120L
        private const val CALL_TIMEOUT_SECONDS = 300L
        private const val MAX_ATTEMPTS = 5
        private const val MAX_MULTI_KEY_ATTEMPTS = 8
        private const val RETRY_DELAY_MILLIS = 1_000L
        private const val RETRY_BUDGET_MILLIS = 480_000L
        private const val RETRY_JITTER_RATIO = 0.2
        private const val REQUEST_TIMEOUT = 408
        private val DEFAULT_RETRY_DELAYS_MILLIS = listOf(2_000L, 5_000L, 15_000L, 30_000L)
        private const val DEFAULT_RATE_LIMIT_COOLDOWN_MILLIS = 60_000L
        private const val MAX_RATE_LIMIT_COOLDOWN_MILLIS = 86_400_000L
        private const val MAX_INLINE_REQUEST_BYTES = 100_000_000
        private const val MAX_ERROR_BODY_LOG_CHARS = 2_000
        private const val MAX_RAW_OUTPUT_LOG_CHARS = 1_500
        private const val REDACTED_KEY = "<REDACTED>"
        private const val FINISH_REASON_KEY = "finish_reason"
        private const val FINISH_REASON_CAMEL_KEY = "finishReason"
        private const val STOP_REASON_KEY = "stop_reason"
        private const val INCOMPLETE_DETAILS_KEY = "incomplete_details"
        private const val USAGE_KEY = "usage"
        private const val USAGE_METADATA_KEY = "usageMetadata"
        private const val UNAUTHORIZED = 401
        private const val FORBIDDEN = 403
        private const val SERVER_ERROR_START = 500
        private const val SERVER_ERROR_END = 599
        private val RETRY_IN_REGEX = Regex(
            """retry\s+in\s+(?:(\d+)h)?(?:(\d+)m)?(\d+(?:\.\d+)?)s""",
            RegexOption.IGNORE_CASE
        )
    }

    private val apiKeys: List<String> = (listOf(apiKey) + fallbackKeys)
        .flatMap { it.split(',') }
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinct()

    private val rateLimitedUntilMillis = ConcurrentHashMap<String, Long>()
    private val invalidKeys = ConcurrentHashMap.newKeySet<String>()

    private val client = httpClient.newBuilder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false).followRedirects(false).followSslRedirects(false).build()

    @Inject
    constructor(
        httpClient: OkHttpClient,
        @Named(AppConstant.GEMINI_API_KEY) apiKey: String,
        @Named(AppConstant.GEMINI_API_KEYS) fallbackKeys: List<String>
    ) : this(
        httpClient = httpClient,
        apiKey = apiKey,
        fallbackKeys = fallbackKeys,
        retryDelaysMillis = DEFAULT_RETRY_DELAYS_MILLIS
    )

    suspend fun evaluate(evidence: AssessmentEvidence, wav: ByteArray): SpeakingEvaluation = withContext(Dispatchers.IO) {
        require(apiKeys.isNotEmpty())
        val promptText = AssessmentPrompt.create(evidence)
        val wavDurationSeconds =
            ((wav.size - AssessmentAudioRecorder.WAV_HEADER_BYTES).coerceAtLeast(0)).toDouble() /
                AssessmentAudioRecorder.BYTES_PER_SECOND
        val textItem = JSONObject().put(GeminiWireField.TYPE, GeminiWireField.TEXT).put(GeminiWireField.TEXT, promptText)
        val format = JSONObject()
            .put(GeminiWireField.TYPE, GeminiWireField.TEXT)
            .put(GeminiWireField.INTERACTIONS_MIME_TYPE, GeminiWireField.JSON_MIME_TYPE)
            .put(
                GeminiWireField.SCHEMA,
                SpeakingEvaluationResponse.createSchema(evidence.requiredActions.map { it.requiredActionId })
            )
        val audioItem = JSONObject()
            .put(GeminiWireField.TYPE, GeminiWireField.AUDIO)
            .put(GeminiWireField.INTERACTIONS_MIME_TYPE, GeminiWireField.WAV_MIME_TYPE)
            .put(GeminiWireField.DATA, Base64.getEncoder().encodeToString(wav))
        val body = createRequestBody(textItem = textItem, audioItem = audioItem, format = format)
        val failedKeysInCall = mutableSetOf<String>()
        var previousKey: String? = null
        val retryDeadlineMillis = System.currentTimeMillis() + RETRY_BUDGET_MILLIS
        val maxAttempts = apiKeys.size.coerceIn(MAX_ATTEMPTS, MAX_MULTI_KEY_ATTEMPTS)
        for (attempt in 0 until maxAttempts) {
            currentCoroutineContext().ensureActive()
            val selectedKey = selectKey(failedKeysInCall, previousKey)
            previousKey = selectedKey
            val keyIndex = apiKeys.indexOf(selectedKey)
            val startedAtNanos = System.nanoTime()
            var rawResponseBody: String? = null
            var rawModelOutput: String? = null
            fun attemptLog(httpStatus: Int, latencyMs: Long): String =
                "attempt=$attempt model=${GeminiConfig.GRADING_MODEL} keyIndex=$keyIndex wavBytes=${wav.size} " +
                    "wavDurationSec=${String.format(Locale.ROOT, "%.2f", wavDurationSeconds)} " +
                    "promptChars=${promptText.length} requestBodyBytes=${body.size} " +
                    "httpStatus=$httpStatus latencyMs=$latencyMs"
            try {
                val request = Request.Builder()
                    .url(GeminiConfig.INTERACTIONS_ENDPOINT)
                    .header(GeminiWireField.API_KEY_HEADER, selectedKey)
                    .post(body.toRequestBody(GeminiWireField.JSON_MIME_TYPE.toMediaType()))
                    .build()
                val httpResponse = client.awaitGeminiResponse(request)
                val responseBody = httpResponse.body ?: throw JSONException(GeminiWireField.CONTENT)
                rawResponseBody = responseBody
                val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos)
                logGrading {
                    val responseBytes = responseBody.toByteArray(Charsets.UTF_8).size
                    "${attemptLog(httpResponse.statusCode, latencyMs)} " +
                        "responseBytes=$responseBytes ${formatResponseDiagnostics(responseBody)}"
                }
                val modelOutput = readOutput(responseBody)
                rawModelOutput = modelOutput
                return@withContext SpeakingEvaluationResponse(modelOutput).toDomain()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (parseFailure: JSONException) {
                logGrading(isWarning = true) {
                    val sample = redactAndTruncate(rawModelOutput ?: rawResponseBody, MAX_RAW_OUTPUT_LOG_CHARS)
                    "parseFailure attempt=$attempt model=${GeminiConfig.GRADING_MODEL} keyIndex=$keyIndex " +
                        "exception=${parseFailure::class.java.name} message=${parseFailure.message} " +
                        "rawOutput=$sample"
                }
                throw parseFailure
            } catch (failure: IOException) {
                val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos)
                logGrading(isWarning = true) {
                    if (failure is GeminiHttpException) {
                        val responseBytes = failure.errorBody?.toByteArray(Charsets.UTF_8)?.size ?: 0
                        val errorSnippet = redactAndTruncate(failure.errorBody, MAX_ERROR_BODY_LOG_CHARS)
                        "${attemptLog(failure.statusCode, latencyMs)} " +
                            "responseBytes=$responseBytes errorBody=$errorSnippet"
                    } else {
                        "${attemptLog(GeminiHttpException.UNKNOWN_STATUS, latencyMs)} " +
                            "exception=${failure::class.java.name} message=${failure.message}"
                    }
                }
                val retryDelayMillis =
                    handleFailure(
                        failure = failure,
                        selectedKey = selectedKey,
                        failedKeysInCall = failedKeysInCall,
                        attempt = attempt,
                        maxAttempts = maxAttempts,
                        retryDeadlineMillis = retryDeadlineMillis
                    )
                if (retryDelayMillis > 0L) delay(retryDelayMillis)
            }
        }
        throw IOException()
    }

    private fun createRequestBody(textItem: JSONObject, audioItem: JSONObject, format: JSONObject): ByteArray {
        val input = JSONArray().put(textItem).put(audioItem)
        val generationConfig = JSONObject().put(GeminiWireField.THINKING_LEVEL, GeminiConfig.GRADING_THINKING_LEVEL)
        val body =
            JSONObject()
                .put(GeminiWireField.MODEL, GeminiConfig.GRADING_MODEL)
                .put(GeminiWireField.STORE, false)
                .put(GeminiWireField.INPUT, input)
                .put(GeminiWireField.RESPONSE_FORMAT, format)
                .put(GeminiWireField.INTERACTIONS_GENERATION_CONFIG, generationConfig)
                .toString()
                .toByteArray(Charsets.UTF_8)
        require(body.size <= MAX_INLINE_REQUEST_BYTES)
        return body
    }

    private fun handleFailure(
        failure: IOException,
        selectedKey: String,
        failedKeysInCall: MutableSet<String>,
        attempt: Int,
        maxAttempts: Int,
        retryDeadlineMillis: Long
    ): Long {
        var rotatedToAnotherKey = false
        if (failure is GeminiHttpException) {
            when (failure.statusCode) {
                AppConstant.TOO_MANY_REQUESTS -> {
                    val cooldownMillis = parseRetryDelayMillis(failure.retryAfterHeader, failure.errorBody)
                    rateLimitedUntilMillis[selectedKey] = System.currentTimeMillis() + cooldownMillis
                    rotatedToAnotherKey = apiKeys.size > 1
                }
                UNAUTHORIZED, FORBIDDEN -> {
                    invalidKeys += selectedKey
                    failedKeysInCall += selectedKey
                    rotatedToAnotherKey = apiKeys.any { it !in invalidKeys }
                }
                else -> Unit
            }
        }
        val isTransient = isTransientFailure(failure) || rotatedToAnotherKey
        val hasRemainingCandidate = usableKeys(failedKeysInCall).isNotEmpty()
        val retryDelayMillis = if (rotatedToAnotherKey) 0L else computeRetryDelayMillis(attempt)
        val isWithinBudget = System.currentTimeMillis() + retryDelayMillis < retryDeadlineMillis
        if (!isTransient || !hasRemainingCandidate || !isWithinBudget || attempt == maxAttempts - 1) {
            throw failure
        }
        return retryDelayMillis
    }

    private fun isTransientFailure(failure: IOException): Boolean {
        val statusCode = (failure as? GeminiHttpException)?.statusCode ?: return true
        return statusCode == GeminiHttpException.UNKNOWN_STATUS ||
            statusCode == REQUEST_TIMEOUT ||
            statusCode == AppConstant.TOO_MANY_REQUESTS ||
            statusCode in SERVER_ERROR_START..SERVER_ERROR_END
    }

    private fun computeRetryDelayMillis(attempt: Int): Long {
        val baseMillis = retryDelaysMillis.getOrNull(attempt) ?: retryDelaysMillis.lastOrNull() ?: 0L
        if (baseMillis <= 0L) return 0L
        val jitterMillis = (baseMillis * RETRY_JITTER_RATIO * Math.random()).toLong()
        return baseMillis + jitterMillis
    }

    private fun usableKeys(failedKeysInCall: Set<String>): List<String> {
        val activeKeys = apiKeys.filter { it !in invalidKeys }.ifEmpty { apiKeys }
        return activeKeys.filter { it !in failedKeysInCall }
    }

    private fun selectKey(failedKeysInCall: Set<String>, previousKey: String?): String {
        val now = System.currentTimeMillis()
        val candidates = usableKeys(failedKeysInCall)
        if (candidates.isEmpty()) throw IOException()
        val available = candidates.filter { key -> (rateLimitedUntilMillis[key] ?: 0L) <= now }
        return available.firstOrNull { it != previousKey }
            ?: available.firstOrNull()
            ?: candidates.minBy { key -> rateLimitedUntilMillis[key] ?: 0L }
    }

    private inline fun logGrading(isWarning: Boolean = false, message: () -> String) {
        if (!BuildConfig.DEBUG) return
        if (isWarning) Log.w(GeminiConfig.GRADING_LOG_TAG, message())
        else Log.d(GeminiConfig.GRADING_LOG_TAG, message())
    }

    private fun formatResponseDiagnostics(responseBody: String): String =
        try {
            val json = JSONObject(responseBody)
            val status = json.optString(GeminiWireField.STATUS).ifBlank { "missing" }
            val finishReason = json.optString(FINISH_REASON_KEY)
                .ifBlank { json.optString(FINISH_REASON_CAMEL_KEY) }
                .ifBlank { json.optString(STOP_REASON_KEY) }
                .ifBlank { json.optJSONObject(INCOMPLETE_DETAILS_KEY)?.toString().orEmpty() }
                .ifBlank { "none" }
            val usage = (json.optJSONObject(USAGE_KEY) ?: json.optJSONObject(USAGE_METADATA_KEY))
                ?.toString()
                ?: "none"
            "interactionStatus=$status finishReason=$finishReason usage=$usage"
        } catch (_: Exception) {
            "interactionStatus=unparseable finishReason=unparseable usage=none"
        }

    private fun redactAndTruncate(raw: String?, maxChars: Int): String {
        if (raw.isNullOrEmpty()) return ""
        var cleaned: String = raw
        for (key in apiKeys) {
            if (key.isNotEmpty() && cleaned.contains(key)) {
                cleaned = cleaned.replace(key, REDACTED_KEY)
            }
        }
        return cleaned.take(maxChars)
    }

    private fun parseRetryDelayMillis(retryAfterHeader: String?, errorBody: String?): Long {
        val headerSeconds = retryAfterHeader?.trim()?.toLongOrNull()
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

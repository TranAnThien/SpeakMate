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
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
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

class GeminiAssessmentClient(
    httpClient: OkHttpClient,
    apiKey: String,
    fallbackKeys: List<String>,
    private val retryDelaysMillis: List<Long>
) {
    private val apiKeys: List<String> = (listOf(apiKey) + fallbackKeys)
        .flatMap { it.split(',') }
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinct()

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

    constructor(
        httpClient: OkHttpClient,
        apiKey: String
    ) : this(
        httpClient = httpClient,
        apiKey = apiKey,
        fallbackKeys = emptyList(),
        retryDelaysMillis = DEFAULT_RETRY_DELAYS_MILLIS
    )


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
        private const val UNKNOWN_STATUS = -1
        private const val INLINE_REQUEST_OVERHEAD_BYTES = 1_000
        private const val FILE_STATE_POLL_DELAY_MILLIS = 2_000L
        private val DEFAULT_RETRY_DELAYS_MILLIS = listOf(2_000L, 5_000L, 15_000L, 30_000L)
        private const val DEFAULT_RATE_LIMIT_COOLDOWN_MILLIS = 60_000L
        private const val MAX_RATE_LIMIT_COOLDOWN_MILLIS = 86_400_000L
        private const val MAX_INLINE_REQUEST_BYTES = 20_000_000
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
            RegexOption.IGNORE_CASE,
        )
    }

    private class HttpFailure(
        val statusCode: Int,
        val retryDelayMillis: Long? = null,
        val errorBody: String? = null
    ) : IOException()

    private data class HttpResponse(val statusCode: Int, val body: String)

    private data class ResponseDiagnostics(
        val interactionStatus: String,
        val finishReason: String,
        val usage: String
    )

    private val rateLimitedUntilMillis = ConcurrentHashMap<String, Long>()
    private val invalidKeys = ConcurrentHashMap.newKeySet<String>()

    private val client = httpClient.newBuilder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false).followRedirects(false).followSslRedirects(false).build()

    private val fileClient = GeminiFileClient(
        client = client,
        fileStatePollDelayMillis = FILE_STATE_POLL_DELAY_MILLIS
    )

    suspend fun evaluate(evidence: AssessmentEvidence, wav: ByteArray): SpeakingEvaluation = withContext(Dispatchers.IO) {
        require(apiKeys.isNotEmpty())
        val promptText = AssessmentPrompt.create(evidence)
        val wavDurationSeconds =
            ((wav.size - AssessmentAudioRecorder.WAV_HEADER_BYTES).coerceAtLeast(0)).toDouble() /
                AssessmentAudioRecorder.BYTES_PER_SECOND
        val textItem = JSONObject().put(GeminiWireField.TYPE, GeminiWireField.TEXT).put(GeminiWireField.TEXT, promptText)
        val format = JSONObject().put(GeminiWireField.TYPE, GeminiWireField.TEXT).put(GeminiWireField.INTERACTIONS_MIME_TYPE, GeminiWireField.JSON_MIME_TYPE)
            .put(GeminiWireField.SCHEMA, SpeakingEvaluationResponse.createSchema(evidence.requiredActions.map { it.requiredActionId }))
        val textRequestBytes = promptText.toByteArray(Charsets.UTF_8).size +
            format.toString().toByteArray(Charsets.UTF_8).size + INLINE_REQUEST_OVERHEAD_BYTES
        require(textRequestBytes <= MAX_INLINE_REQUEST_BYTES)
        val shouldUploadAudio = textRequestBytes + computeBase64Length(wav.size) > MAX_INLINE_REQUEST_BYTES
        val inlineAudioItem = if (shouldUploadAudio) {
            null
        } else {
            JSONObject().put(GeminiWireField.TYPE, GeminiWireField.AUDIO).put(GeminiWireField.INTERACTIONS_MIME_TYPE, GeminiWireField.WAV_MIME_TYPE).put(GeminiWireField.DATA, Base64.getEncoder().encodeToString(wav))
        }
        val uploadedFiles = mutableMapOf<String, GeminiUploadedFile>()
        val failedCandidatesInCall = mutableSetOf<Pair<String, String>>()
        var previousCandidate: Pair<String, String>? = null
        val retryDeadlineMillis = System.currentTimeMillis() + RETRY_BUDGET_MILLIS
        val maxAttempts = if (apiKeys.size > 1) {
            (GeminiConfig.GRADING_MODELS.size * apiKeys.size).coerceIn(MAX_ATTEMPTS, MAX_MULTI_KEY_ATTEMPTS)
        } else {
            MAX_ATTEMPTS
        }
        try {
            for (attempt in 0 until maxAttempts) {
                currentCoroutineContext().ensureActive()
                val candidate = selectCandidate(failedCandidatesInCall, previousCandidate)
                previousCandidate = candidate
                val (selectedKey, modelId) = candidate
                val keyIndex = apiKeys.indexOf(selectedKey)
                val startedAtNanos = System.nanoTime()
                var requestBodyBytes = 0
                var rawResponseBody: String? = null
                var rawModelOutput: String? = null
                try {
                    val audioItem = inlineAudioItem ?: createFileAudioItem(
                        file = uploadedFiles.getOrPut(selectedKey) {
                            fileClient.upload(selectedKey, wav, GeminiWireField.WAV_MIME_TYPE)
                        }
                    )
                    val input = JSONArray().put(textItem).put(audioItem)
                    val generationConfig =
                        JSONObject().put(GeminiWireField.THINKING_LEVEL, GeminiConfig.GRADING_THINKING_LEVEL)
                    val body = JSONObject().put(GeminiWireField.MODEL, modelId).put(GeminiWireField.STORE, false).put(GeminiWireField.INPUT, input).put(GeminiWireField.RESPONSE_FORMAT, format)
                        .put(GeminiWireField.INTERACTIONS_GENERATION_CONFIG, generationConfig)
                        .toString().toByteArray(Charsets.UTF_8)
                    requestBodyBytes = body.size
                    require(body.size <= MAX_INLINE_REQUEST_BYTES)
                    val request =
                        Request.Builder()
                            .url(GeminiConfig.INTERACTIONS_ENDPOINT)
                            .header(GeminiWireField.API_KEY_HEADER, selectedKey)
                            .post(body.toRequestBody(GeminiWireField.JSON_MIME_TYPE.toMediaType()))
                            .build()
                    val httpResponse = execute(request)
                    rawResponseBody = httpResponse.body
                    val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos)
                    if (BuildConfig.DEBUG) {
                        val responseBytes = httpResponse.body.toByteArray(Charsets.UTF_8).size
                        val diagnostics = extractResponseDiagnostics(httpResponse.body)
                        Log.d(
                            GeminiConfig.GRADING_LOG_TAG,
                            "attempt=$attempt model=$modelId keyIndex=$keyIndex wavBytes=${wav.size} " +
                                "wavDurationSec=${String.format(Locale.ROOT, "%.2f", wavDurationSeconds)} promptChars=${promptText.length} " +
                                "requestBodyBytes=$requestBodyBytes uploadedAudio=$shouldUploadAudio httpStatus=${httpResponse.statusCode} " +
                                "latencyMs=$latencyMs responseBytes=$responseBytes " +
                                "interactionStatus=${diagnostics.interactionStatus} " +
                                "finishReason=${diagnostics.finishReason} usage=${diagnostics.usage}"
                        )
                    }
                    val modelOutput = readOutput(httpResponse.body)
                    rawModelOutput = modelOutput
                    return@withContext SpeakingEvaluationResponse(modelOutput).toDomain()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (parseFailure: JSONException) {
                    if (BuildConfig.DEBUG) {
                        val sample = redactAndTruncate(rawModelOutput ?: rawResponseBody, MAX_RAW_OUTPUT_LOG_CHARS)
                        Log.w(
                            GeminiConfig.GRADING_LOG_TAG,
                            "parseFailure attempt=$attempt model=$modelId keyIndex=$keyIndex " +
                                "exception=${parseFailure::class.java.name} message=${parseFailure.message} " +
                                "rawOutput=$sample"
                        )
                    }
                    throw parseFailure
                } catch (failure: IOException) {
                    val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos)
                    if (BuildConfig.DEBUG) {
                        if (failure is HttpFailure) {
                            val responseBytes = failure.errorBody?.toByteArray(Charsets.UTF_8)?.size ?: 0
                            val errorSnippet = redactAndTruncate(failure.errorBody, MAX_ERROR_BODY_LOG_CHARS)
                            Log.w(
                                GeminiConfig.GRADING_LOG_TAG,
                                "attempt=$attempt model=$modelId keyIndex=$keyIndex wavBytes=${wav.size} " +
                                    "wavDurationSec=${String.format(Locale.ROOT, "%.2f", wavDurationSeconds)} promptChars=${promptText.length} " +
                                    "requestBodyBytes=$requestBodyBytes uploadedAudio=$shouldUploadAudio httpStatus=${failure.statusCode} " +
                                    "latencyMs=$latencyMs responseBytes=$responseBytes errorBody=$errorSnippet"
                            )
                        } else {
                            Log.w(
                                GeminiConfig.GRADING_LOG_TAG,
                                "attempt=$attempt model=$modelId keyIndex=$keyIndex wavBytes=${wav.size} " +
                                    "wavDurationSec=${String.format(Locale.ROOT, "%.2f", wavDurationSeconds)} promptChars=${promptText.length} " +
                                    "requestBodyBytes=$requestBodyBytes uploadedAudio=$shouldUploadAudio httpStatus=-1 latencyMs=$latencyMs " +
                                    "exception=${failure::class.java.name} message=${failure.message}"
                            )
                        }
                    }
                    var rotatedToAnotherKey = false
                    if (failure is HttpFailure) {
                        when (failure.statusCode) {
                            AppConstant.TOO_MANY_REQUESTS -> {
                                val cooldownMillis = failure.retryDelayMillis ?: DEFAULT_RATE_LIMIT_COOLDOWN_MILLIS
                                rateLimitedUntilMillis[candidateKey(selectedKey, modelId)] =
                                    System.currentTimeMillis() + cooldownMillis
                                rotatedToAnotherKey = apiKeys.size > 1
                            }
                            UNAUTHORIZED, FORBIDDEN -> {
                                invalidKeys += selectedKey
                                failedCandidatesInCall += selectedKey to modelId
                                rotatedToAnotherKey = apiKeys.any { it !in invalidKeys }
                            }
                            else -> Unit
                        }
                    }
                    val isTransient = isTransientFailure(failure) || rotatedToAnotherKey
                    val hasRemainingCandidate = hasCandidate(failedCandidatesInCall)
                    val retryDelayMillis = if (rotatedToAnotherKey) 0L else computeRetryDelayMillis(attempt)
                    val isWithinBudget = System.currentTimeMillis() + retryDelayMillis < retryDeadlineMillis
                    if (!isTransient || !hasRemainingCandidate || !isWithinBudget || attempt == maxAttempts - 1) {
                        throw failure
                    }
                    if (retryDelayMillis > 0L) delay(retryDelayMillis)
                }
            }
            throw IOException()
        } finally {
            deleteUploadedFiles(uploadedFiles)
        }
    }

    private fun isTransientFailure(failure: IOException): Boolean {
        val statusCode = when (failure) {
            is HttpFailure -> failure.statusCode
            is GeminiFileClient.UploadFailure -> failure.statusCode
            else -> return true
        }
        return statusCode == UNKNOWN_STATUS ||
            statusCode == REQUEST_TIMEOUT ||
            statusCode == AppConstant.TOO_MANY_REQUESTS ||
            statusCode in SERVER_ERROR_START..SERVER_ERROR_END
    }

    private fun computeBase64Length(byteCount: Int): Int = (byteCount + 2) / 3 * 4

    private fun createFileAudioItem(file: GeminiUploadedFile): JSONObject =
        JSONObject()
            .put(GeminiWireField.TYPE, GeminiWireField.AUDIO)
            .put(GeminiWireField.INTERACTIONS_MIME_TYPE, GeminiWireField.WAV_MIME_TYPE)
            .put(GeminiWireField.URI, file.uri)

    private suspend fun deleteUploadedFiles(uploadedFiles: Map<String, GeminiUploadedFile>) {
        if (uploadedFiles.isEmpty()) return
        withContext(NonCancellable) {
            uploadedFiles.forEach { (apiKey, file) ->
                try {
                    fileClient.delete(apiKey, file)
                } catch (failure: IOException) {
                    if (BuildConfig.DEBUG) {
                        Log.w(
                            GeminiConfig.GRADING_LOG_TAG,
                            "fileDeleteFailed exception=${failure::class.java.name}"
                        )
                    }
                }
            }
        }
    }

    private fun computeRetryDelayMillis(attempt: Int): Long {
        val baseMillis = retryDelaysMillis.getOrNull(attempt) ?: retryDelaysMillis.lastOrNull() ?: 0L
        if (baseMillis <= 0L) return 0L
        val jitterMillis = (baseMillis * RETRY_JITTER_RATIO * Math.random()).toLong()
        return baseMillis + jitterMillis
    }

    private fun buildCandidates(failedCandidatesInCall: Set<Pair<String, String>>): List<Pair<String, String>> {
        val usableKeys = apiKeys.filter { it !in invalidKeys }.ifEmpty { apiKeys }
        return buildList {
            for (model in GeminiConfig.GRADING_MODELS) {
                for (key in usableKeys) {
                    if ((key to model) !in failedCandidatesInCall) add(key to model)
                }
            }
        }
    }

    private fun hasCandidate(failedCandidatesInCall: Set<Pair<String, String>>): Boolean =
        buildCandidates(failedCandidatesInCall).isNotEmpty()

    private fun selectCandidate(
        failedCandidatesInCall: Set<Pair<String, String>>,
        previousCandidate: Pair<String, String>?
    ): Pair<String, String> {
        val now = System.currentTimeMillis()
        val candidates = buildCandidates(failedCandidatesInCall)
        if (candidates.isEmpty()) throw IOException()
        val available = candidates.filter { (key, model) ->
            (rateLimitedUntilMillis[candidateKey(key, model)] ?: 0L) <= now
        }
        return available.firstOrNull { it != previousCandidate }
            ?: available.firstOrNull()
            ?: candidates.minBy { (key, model) -> rateLimitedUntilMillis[candidateKey(key, model)] ?: 0L }
    }

    private fun candidateKey(apiKey: String, modelId: String): String = "$apiKey::$modelId"

    private suspend fun execute(request: Request): HttpResponse = suspendCancellableCoroutine { continuation ->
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
                            throw HttpFailure(statusCode = it.code, retryDelayMillis = retryDelay, errorBody = bodyText)
                        }
                        val text = bodyText ?: throw JSONException(GeminiWireField.CONTENT)
                        if (continuation.isActive) continuation.resume(HttpResponse(statusCode = it.code, body = text))
                    } catch (failure: Exception) {
                        if (continuation.isActive) continuation.resumeWithException(failure)
                    }
                }
            }
        })
    }

    private fun extractResponseDiagnostics(responseBody: String): ResponseDiagnostics =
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
            ResponseDiagnostics(interactionStatus = status, finishReason = finishReason, usage = usage)
        } catch (_: Exception) {
            ResponseDiagnostics(interactionStatus = "unparseable", finishReason = "unparseable", usage = "none")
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

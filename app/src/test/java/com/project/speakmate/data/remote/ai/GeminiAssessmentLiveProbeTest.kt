package com.project.speakmate.data.remote.ai

import com.project.speakmate.data.dto.SpeakingEvaluationResponse
import com.project.speakmate.domain.model.AssessmentEvidence
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.domain.model.RequiredAction
import com.project.speakmate.domain.model.SenderType
import com.project.speakmate.domain.model.SpeakingEvaluation
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.TranscriptMessage
import com.project.speakmate.domain.rules.AssessmentRules
import com.project.speakmate.utils.AppConstant
import java.io.File
import java.io.IOException
import java.util.Base64
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okio.Buffer
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class GeminiAssessmentLiveProbeTest {
    companion object {
        private const val ENV_API_KEY = "GEMINI_API_KEY"
        private const val ENV_API_KEYS = "GEMINI_API_KEYS"
        private const val PROBE_DIR_NAME = "tools/grading-probe"
        private const val ENV_FILE_NAME = ".env"
        private const val ENV_COMMENT_PREFIX = "#"
        private const val ENV_EXPORT_PREFIX = "export "
        private const val TRANSCRIPTS_DIR_NAME = "transcripts"
        private const val AUDIO_DIR_NAME = "audio"
        private const val OUT_DIR_NAME = "out"
        private const val VARIANT_PRACTICE_1M = "practice_1m"
        private const val VARIANT_PRACTICE_4M = "practice_4m"
        private const val VARIANT_PRACTICE_10M = "practice_10m"
        private const val VARIANT_PLACEMENT_4M = "placement_4m"
        private const val PRIMARY_MODEL = "gemini-3.5-flash-lite"
        private const val MAX_INLINE_REQUEST_BYTES = 20_000_000
        private const val WAV_HEADER_BYTES = 44
        private const val WAV_BYTES_PER_SECOND = AppConstant.CALL_INPUT_SAMPLE_RATE * AppConstant.PCM16_BYTES_PER_SAMPLE
        private const val JSON_INDENT = 2
        private const val MAX_PEEK_BYTES = 10L * 1024L * 1024L
        private const val HEADER_SEPARATOR = "---"
        private const val FIELD_SEPARATOR = "|"
        private const val SENDER_USER = "USER"
        private const val SENDER_AI_INTERRUPTED = "AI_INTERRUPTED"
        private const val FINISH_REASON_KEY = "finish_reason"
        private const val FINISH_REASON_CAMEL_KEY = "finishReason"
        private const val STOP_REASON_KEY = "stop_reason"
        private const val INCOMPLETE_DETAILS_KEY = "incomplete_details"
        private const val USAGE_KEY = "usage"
        private const val USAGE_METADATA_KEY = "usageMetadata"
        private val WHITESPACE = Regex("\\s+")
        private val PUNCTUATION = Regex("\\p{P}+")
    }

    private data class ProbeFixture(
        val variant: String,
        val flow: String,
        val targetLevel: SpeakingLevel,
        val communicativeGoal: String,
        val requiredActions: List<RequiredAction>,
        val transcript: List<TranscriptMessage>
    )

    private data class RequestSizes(
        val wavBytes: Int,
        val wavDurationMillis: Long,
        val wavDurationSeconds: Double,
        val promptChars: Int,
        val schemaChars: Int,
        val base64AudioChars: Int,
        val requestBodyBytes: Int,
        val exceedsMaxInlineRequestBytes: Boolean,
        val transcriptTurnCount: Int,
        val userTurnCount: Int,
        val requiredActionCount: Int
    )

    private data class AttemptRecord(
        val attemptIndex: Int,
        val model: String,
        val requestBodyBytes: Long,
        val statusCode: Int,
        val latencyMs: Long,
        val responseBytes: Int,
        val interactionStatus: String?,
        val finishReason: String?,
        val tokenUsage: JSONObject?,
        val rawModelText: String?,
        val errorBody: String?,
        val ioException: String?
    )

    private class ProbeRecordingInterceptor : Interceptor {
        val attempts = mutableListOf<AttemptRecord>()

        override fun intercept(chain: Interceptor.Chain): Response {
            val attemptIndex = attempts.size
            val request = chain.request()
            val requestBodyBytes = request.body?.contentLength() ?: -1L
            val model = extractModelFromRequest(request)
            val startedAtNanos = System.nanoTime()
            try {
                val response = chain.proceed(request)
                val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos)
                val bodyText = response.peekBody(MAX_PEEK_BYTES).string()
                val responseBytes = bodyText.toByteArray(Charsets.UTF_8).size
                if (response.isSuccessful) {
                    val parsedMeta = parseSuccessMeta(bodyText)
                    attempts += AttemptRecord(
                        attemptIndex = attemptIndex,
                        model = model,
                        requestBodyBytes = requestBodyBytes,
                        statusCode = response.code,
                        latencyMs = latencyMs,
                        responseBytes = responseBytes,
                        interactionStatus = parsedMeta.interactionStatus,
                        finishReason = parsedMeta.finishReason,
                        tokenUsage = parsedMeta.tokenUsage,
                        rawModelText = parsedMeta.rawModelText,
                        errorBody = null,
                        ioException = null
                    )
                } else {
                    attempts += AttemptRecord(
                        attemptIndex = attemptIndex,
                        model = model,
                        requestBodyBytes = requestBodyBytes,
                        statusCode = response.code,
                        latencyMs = latencyMs,
                        responseBytes = responseBytes,
                        interactionStatus = null,
                        finishReason = null,
                        tokenUsage = null,
                        rawModelText = null,
                        errorBody = bodyText,
                        ioException = null
                    )
                }
                return response
            } catch (failure: IOException) {
                val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos)
                attempts += AttemptRecord(
                    attemptIndex = attemptIndex,
                    model = model,
                    requestBodyBytes = requestBodyBytes,
                    statusCode = -1,
                    latencyMs = latencyMs,
                    responseBytes = 0,
                    interactionStatus = null,
                    finishReason = null,
                    tokenUsage = null,
                    rawModelText = null,
                    errorBody = null,
                    ioException = "${failure::class.java.name}: ${failure.message}"
                )
                throw failure
            }
        }

        private fun extractModelFromRequest(request: okhttp3.Request): String =
            try {
                val buffer = Buffer()
                request.body?.writeTo(buffer)
                val raw = buffer.readUtf8()
                val match = Regex("\"model\"\\s*:\\s*\"([^\"]+)\"").find(raw)
                match?.groupValues?.get(1).orEmpty().ifBlank { "unknown" }
            } catch (_: Exception) {
                "unknown"
            }

        private data class SuccessMeta(
            val interactionStatus: String?,
            val finishReason: String?,
            val tokenUsage: JSONObject?,
            val rawModelText: String?
        )

        private fun parseSuccessMeta(bodyText: String): SuccessMeta =
            try {
                val json = JSONObject(bodyText)
                val status = json.optString(GeminiWireField.STATUS).ifBlank { null }
                val finishReason = json.optString(FINISH_REASON_KEY)
                    .ifBlank { json.optString(FINISH_REASON_CAMEL_KEY) }
                    .ifBlank { json.optString(STOP_REASON_KEY) }
                    .ifBlank { json.optJSONObject(INCOMPLETE_DETAILS_KEY)?.toString().orEmpty() }
                    .ifBlank { null }
                val usage = json.optJSONObject(USAGE_KEY) ?: json.optJSONObject(USAGE_METADATA_KEY)
                val rawModelText = extractModelText(json)
                SuccessMeta(
                    interactionStatus = status,
                    finishReason = finishReason,
                    tokenUsage = usage,
                    rawModelText = rawModelText
                )
            } catch (_: Exception) {
                SuccessMeta(
                    interactionStatus = null,
                    finishReason = null,
                    tokenUsage = null,
                    rawModelText = bodyText
                )
            }

        private fun extractModelText(json: JSONObject): String? {
            val steps = json.optJSONArray(GeminiWireField.STEPS) ?: return null
            val text = buildString {
                for (index in 0 until steps.length()) {
                    val step = steps.optJSONObject(index) ?: continue
                    if (step.optString(GeminiWireField.TYPE) != GeminiWireField.MODEL_OUTPUT) continue
                    val content = step.optJSONArray(GeminiWireField.CONTENT) ?: continue
                    for (part in 0 until content.length()) {
                        val item = content.optJSONObject(part) ?: continue
                        if (item.optString(GeminiWireField.TYPE) == GeminiWireField.TEXT) {
                            append(item.optString(GeminiWireField.TEXT))
                        }
                    }
                }
            }
            return text.ifEmpty { null }
        }
    }

    @Test
    fun probePracticeOneMinuteWithRequiredActions() {
        runProbe(VARIANT_PRACTICE_1M)
    }

    @Test
    fun probePracticeFourMinutesWithRequiredActions() {
        runProbe(VARIANT_PRACTICE_4M)
    }

    @Test
    fun probePracticeTenMinutesLongConversationWithRequiredActions() {
        runProbe(VARIANT_PRACTICE_10M)
    }

    @Test
    fun probePlacementFourMinutesWithoutRequiredActions() {
        runProbe(VARIANT_PLACEMENT_4M)
    }

    private fun runProbe(variant: String) {
        val probeDir = resolveProbeDir()
        val transcriptFile = File(File(probeDir, TRANSCRIPTS_DIR_NAME), "$variant.txt")
        val audioFile = File(File(probeDir, AUDIO_DIR_NAME), "$variant.wav")
        assertTrue("Missing transcript fixture: ${transcriptFile.absolutePath}", transcriptFile.isFile)
        assertTrue("Missing audio fixture: ${audioFile.absolutePath}", audioFile.isFile)

        val fixture = parseFixture(transcriptFile)
        val wavBytes = audioFile.readBytes()
        val wavDurationMillis = computeWavDurationMillis(wavBytes.size)
        val evidence = AssessmentEvidence(
            targetLevel = fixture.targetLevel,
            communicativeGoal = fixture.communicativeGoal,
            requiredActions = fixture.requiredActions,
            callOutcome = CallOutcome.COMPLETED,
            failure = null,
            hasUserSpeech = true,
            transcript = fixture.transcript,
            audioDurationMillis = wavDurationMillis,
            assessmentAudioId = UUID.randomUUID().toString()
        )
        val sizes = computeRequestSizes(evidence, wavBytes, wavDurationMillis)
        val evidenceProblem = AssessmentRules.findEvidenceProblem(evidence)

        println(
            String.format(
                Locale.ROOT,
                "[GRADING-PROBE] variant=%s flow=%s level=%s turns=%d userTurns=%d requiredActions=%d " +
                    "wavBytes=%d wavDurationSec=%.2f promptChars=%d schemaChars=%d base64AudioChars=%d " +
                    "requestBodyBytes=%d exceeds20MB=%s evidenceProblem=%s",
                fixture.variant,
                fixture.flow,
                fixture.targetLevel.name,
                sizes.transcriptTurnCount,
                sizes.userTurnCount,
                sizes.requiredActionCount,
                sizes.wavBytes,
                sizes.wavDurationSeconds,
                sizes.promptChars,
                sizes.schemaChars,
                sizes.base64AudioChars,
                sizes.requestBodyBytes,
                sizes.exceedsMaxInlineRequestBytes.toString(),
                evidenceProblem?.name ?: "NONE"
            )
        )

        val outDir = File(probeDir, OUT_DIR_NAME).apply { mkdirs() }
        val outFile = File(outDir, "$variant.json")
        val apiKey = readSetting(probeDir, ENV_API_KEY)
        if (apiKey.isBlank()) {
            writeDryRunReport(
                outFile = outFile,
                fixture = fixture,
                sizes = sizes,
                evidenceProblem = evidenceProblem?.name
            )
            assumeTrue("Skipping live Gemini grading probe because $ENV_API_KEY is not set", false)
            return
        }

        val fallbackKeys = readSetting(probeDir, ENV_API_KEYS)
            .split(',')
            .map(String::trim)
            .filter(String::isNotEmpty)
        val recorder = ProbeRecordingInterceptor()
        val httpClient = OkHttpClient.Builder().addInterceptor(recorder).build()
        val startedAtNanos = System.nanoTime()
        var evaluation: SpeakingEvaluation? = null
        var parseResult = "NOT_ATTEMPTED"
        var clientFailure: Throwable? = null
        try {
            val client = GeminiAssessmentClient(
                httpClient = httpClient,
                apiKey = apiKey,
                fallbackKeys = fallbackKeys
            )
            evaluation = runBlocking { client.evaluate(evidence, wavBytes) }
            parseResult = "OK"
        } catch (failure: JSONException) {
            clientFailure = failure
            parseResult = "JSONException: ${failure.message}"
        } catch (failure: Exception) {
            clientFailure = failure
            parseResult = "${failure::class.java.simpleName}: ${failure.message}"
        } finally {
            httpClient.dispatcher.executorService.shutdownNow()
            httpClient.connectionPool.evictAll()
        }
        val totalLatencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos)

        val ruleProblem = evaluation?.let { AssessmentRules.findEvaluationProblem(evidence, it) }
        val ruleDetail = evaluation?.let {
            if (ruleProblem != null) describeRuleRejection(evidence, it) else null
        }
        val finalOutcome = when {
            evaluation != null -> describeOutcome(AssessmentRules.assess(evidence, evaluation))
            clientFailure != null -> "CLIENT_FAILURE(${clientFailure::class.java.simpleName}: ${clientFailure.message})"
            else -> "UNKNOWN"
        }

        writeLiveReport(
            outFile = outFile,
            fixture = fixture,
            sizes = sizes,
            evidenceProblem = evidenceProblem?.name,
            attempts = recorder.attempts,
            totalLatencyMs = totalLatencyMs,
            parseResult = parseResult,
            ruleProblem = ruleProblem?.name,
            ruleDetail = ruleDetail,
            finalOutcome = finalOutcome
        )

        println(
            "[GRADING-PROBE] LIVE variant=$variant statusCodes=${recorder.attempts.map { it.statusCode }} " +
                "totalLatencyMs=$totalLatencyMs parseResult=$parseResult " +
                "ruleProblem=${ruleProblem?.name ?: "NONE"} ruleDetail=${ruleDetail ?: "NONE"} " +
                "finalOutcome=$finalOutcome report=${outFile.absolutePath}"
        )
    }

    private fun readSetting(probeDir: File, name: String): String {
        val fromEnvironment = System.getenv(name).orEmpty().trim()
        if (fromEnvironment.isNotEmpty()) return fromEnvironment
        val envFile = File(probeDir.parentFile?.parentFile, ENV_FILE_NAME)
        if (!envFile.isFile) return ""
        return envFile.readLines()
            .asSequence()
            .map(String::trim)
            .filter { it.isNotEmpty() && !it.startsWith(ENV_COMMENT_PREFIX) }
            .map { it.removePrefix(ENV_EXPORT_PREFIX).trim() }
            .filter { it.substringBefore('=').trim() == name }
            .map { it.substringAfter('=').trim().trim('"', '\'') }
            .lastOrNull()
            .orEmpty()
    }

    private fun resolveProbeDir(): File {
        var current: File? = File(System.getProperty("user.dir")).absoluteFile
        while (current != null) {
            val candidate = File(current, PROBE_DIR_NAME)
            if (candidate.isDirectory) return candidate
            current = current.parentFile
        }
        error("Could not locate $PROBE_DIR_NAME from ${System.getProperty("user.dir")}")
    }

    private fun parseFixture(file: File): ProbeFixture {
        var variant = file.nameWithoutExtension
        var flow = "practice"
        var targetLevel = SpeakingLevel.A2
        var communicativeGoal = ""
        val requiredActions = mutableListOf<RequiredAction>()
        val transcript = mutableListOf<TranscriptMessage>()
        var inBody = false
        var orderIndex = 0

        for (rawLine in file.readLines(Charsets.UTF_8)) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (!inBody) {
                if (line == HEADER_SEPARATOR) {
                    inBody = true
                    continue
                }
                val eqIndex = line.indexOf('=')
                if (eqIndex <= 0) continue
                val key = line.substring(0, eqIndex).trim()
                val value = line.substring(eqIndex + 1).trim()
                when (key) {
                    "variant" -> variant = value
                    "flow" -> flow = value
                    "targetLevel" -> targetLevel = SpeakingLevel.valueOf(value)
                    "communicativeGoal" -> communicativeGoal = value
                    "requiredAction" -> {
                        val parts = value.split(FIELD_SEPARATOR, limit = 2)
                        if (parts.size == 2) {
                            requiredActions += RequiredAction(
                                requiredActionId = parts[0].trim(),
                                description = parts[1].trim()
                            )
                        }
                    }
                }
            } else {
                val parts = line.split(FIELD_SEPARATOR, limit = 2)
                if (parts.size != 2) continue
                val senderToken = parts[0].trim()
                val content = parts[1].trim()
                val senderType = if (senderToken == SENDER_USER) SenderType.USER else SenderType.AI
                val isInterrupted = senderToken == SENDER_AI_INTERRUPTED
                transcript += TranscriptMessage(
                    messageId = "message_$orderIndex",
                    senderType = senderType,
                    content = content,
                    orderIndex = orderIndex,
                    isFinal = true,
                    isInterrupted = isInterrupted
                )
                orderIndex++
            }
        }
        return ProbeFixture(
            variant = variant,
            flow = flow,
            targetLevel = targetLevel,
            communicativeGoal = communicativeGoal,
            requiredActions = requiredActions,
            transcript = transcript
        )
    }

    private fun computeWavDurationMillis(wavSize: Int): Long {
        val payloadBytes = (wavSize - WAV_HEADER_BYTES).coerceAtLeast(0).toLong()
        return payloadBytes * AppConstant.MILLIS_PER_SECOND / WAV_BYTES_PER_SECOND
    }

    private fun computeRequestSizes(
        evidence: AssessmentEvidence,
        wavBytes: ByteArray,
        wavDurationMillis: Long
    ): RequestSizes {
        val promptText = AssessmentPrompt.create(evidence)
        val schema = SpeakingEvaluationResponse.createSchema(evidence.requiredActions.map { it.requiredActionId })
        val base64Audio = Base64.getEncoder().encodeToString(wavBytes)
        val input = JSONArray()
            .put(JSONObject().put(GeminiWireField.TYPE, GeminiWireField.TEXT).put(GeminiWireField.TEXT, promptText))
            .put(
                JSONObject()
                    .put(GeminiWireField.TYPE, GeminiWireField.AUDIO)
                    .put(GeminiWireField.INTERACTIONS_MIME_TYPE, GeminiWireField.WAV_MIME_TYPE)
                    .put(GeminiWireField.DATA, base64Audio)
            )
        val format = JSONObject()
            .put(GeminiWireField.TYPE, GeminiWireField.TEXT)
            .put(GeminiWireField.INTERACTIONS_MIME_TYPE, GeminiWireField.JSON_MIME_TYPE)
            .put(GeminiWireField.SCHEMA, schema)
        val bodyBytes = JSONObject()
            .put(GeminiWireField.MODEL, PRIMARY_MODEL)
            .put(GeminiWireField.STORE, false)
            .put(GeminiWireField.INPUT, input)
            .put(GeminiWireField.RESPONSE_FORMAT, format)
            .toString()
            .toByteArray(Charsets.UTF_8)
            .size
        return RequestSizes(
            wavBytes = wavBytes.size,
            wavDurationMillis = wavDurationMillis,
            wavDurationSeconds = wavDurationMillis.toDouble() / AppConstant.MILLIS_PER_SECOND,
            promptChars = promptText.length,
            schemaChars = schema.toString().length,
            base64AudioChars = base64Audio.length,
            requestBodyBytes = bodyBytes,
            exceedsMaxInlineRequestBytes = bodyBytes > MAX_INLINE_REQUEST_BYTES,
            transcriptTurnCount = evidence.transcript.size,
            userTurnCount = evidence.transcript.count { it.senderType == SenderType.USER },
            requiredActionCount = evidence.requiredActions.size
        )
    }

    private fun buildRequestSizesJson(sizes: RequestSizes): JSONObject = JSONObject()
        .put("wavBytes", sizes.wavBytes)
        .put("wavDurationMillis", sizes.wavDurationMillis)
        .put("wavDurationSeconds", sizes.wavDurationSeconds)
        .put("promptChars", sizes.promptChars)
        .put("schemaChars", sizes.schemaChars)
        .put("base64AudioChars", sizes.base64AudioChars)
        .put("requestBodyBytes", sizes.requestBodyBytes)
        .put("maxInlineRequestBytes", MAX_INLINE_REQUEST_BYTES)
        .put("exceedsMaxInlineRequestBytes", sizes.exceedsMaxInlineRequestBytes)
        .put("transcriptTurnCount", sizes.transcriptTurnCount)
        .put("userTurnCount", sizes.userTurnCount)
        .put("requiredActionCount", sizes.requiredActionCount)

    private fun writeDryRunReport(
        outFile: File,
        fixture: ProbeFixture,
        sizes: RequestSizes,
        evidenceProblem: String?
    ) {
        val report = JSONObject()
            .put("variant", fixture.variant)
            .put("mode", "dry_run")
            .put("flow", fixture.flow)
            .put("targetLevel", fixture.targetLevel.name)
            .put("skipped", true)
            .put("skipReason", "$ENV_API_KEY env var not set")
            .put("requestSizes", buildRequestSizesJson(sizes))
            .put("evidenceProblem", evidenceProblem ?: JSONObject.NULL)
            .put("statusCodesPerAttempt", JSONArray())
            .put("finishReason", JSONObject.NULL)
            .put("tokenUsage", JSONObject.NULL)
            .put("latencyMs", JSONObject.NULL)
            .put("rawModelText", JSONObject.NULL)
            .put("parseResult", "SKIPPED")
            .put("ruleRejectionReason", JSONObject.NULL)
            .put("finalOutcome", "SKIPPED_MISSING_API_KEY")
        outFile.writeText(report.toString(JSON_INDENT), Charsets.UTF_8)
    }

    private fun writeLiveReport(
        outFile: File,
        fixture: ProbeFixture,
        sizes: RequestSizes,
        evidenceProblem: String?,
        attempts: List<AttemptRecord>,
        totalLatencyMs: Long,
        parseResult: String,
        ruleProblem: String?,
        ruleDetail: String?,
        finalOutcome: String
    ) {
        val statusCodes = JSONArray()
        val attemptsArray = JSONArray()
        for (attempt in attempts) {
            statusCodes.put(attempt.statusCode)
            attemptsArray.put(
                JSONObject()
                    .put("attempt", attempt.attemptIndex)
                    .put("model", attempt.model)
                    .put("requestBodyBytes", attempt.requestBodyBytes)
                    .put("statusCode", attempt.statusCode)
                    .put("latencyMs", attempt.latencyMs)
                    .put("responseBytes", attempt.responseBytes)
                    .put("interactionStatus", attempt.interactionStatus ?: JSONObject.NULL)
                    .put("finishReason", attempt.finishReason ?: JSONObject.NULL)
                    .put("tokenUsage", attempt.tokenUsage ?: JSONObject.NULL)
                    .put("errorBody", attempt.errorBody ?: JSONObject.NULL)
                    .put("ioException", attempt.ioException ?: JSONObject.NULL)
            )
        }
        val lastAttempt = attempts.lastOrNull()
        val rejectionSummary = when {
            ruleProblem != null && ruleDetail != null -> "$ruleProblem: $ruleDetail"
            ruleProblem != null -> ruleProblem
            else -> null
        }
        val report = JSONObject()
            .put("variant", fixture.variant)
            .put("mode", "live")
            .put("flow", fixture.flow)
            .put("targetLevel", fixture.targetLevel.name)
            .put("requestSizes", buildRequestSizesJson(sizes))
            .put("evidenceProblem", evidenceProblem ?: JSONObject.NULL)
            .put("statusCodesPerAttempt", statusCodes)
            .put("attempts", attemptsArray)
            .put("interactionStatus", lastAttempt?.interactionStatus ?: JSONObject.NULL)
            .put("finishReason", lastAttempt?.finishReason ?: JSONObject.NULL)
            .put("tokenUsage", lastAttempt?.tokenUsage ?: JSONObject.NULL)
            .put("latencyMs", totalLatencyMs)
            .put("rawModelText", lastAttempt?.rawModelText ?: lastAttempt?.errorBody ?: JSONObject.NULL)
            .put("parseResult", parseResult)
            .put("ruleRejectionReason", rejectionSummary ?: JSONObject.NULL)
            .put("finalOutcome", finalOutcome)
        outFile.writeText(report.toString(JSON_INDENT), Charsets.UTF_8)
    }

    private fun describeRuleRejection(
        evidence: AssessmentEvidence,
        evaluation: SpeakingEvaluation
    ): String {
        val userTurns = evidence.transcript
            .filter { it.senderType == SenderType.USER && it.isFinal && it.content.isNotBlank() }
            .map { normalizeQuote(it.content) }
        val criteria = listOf(
            "range" to evaluation.range,
            "accuracy" to evaluation.accuracy,
            "interaction" to evaluation.interaction,
            "coherence" to evaluation.coherence
        )
        for ((name, criterion) in criteria) {
            val normalized = normalizeQuote(criterion.userQuote)
            if (normalized.isEmpty() || userTurns.none { " $normalized " in " $it " }) {
                return "criterion_quote_mismatch(criterion=$name,isMet=${criterion.isMet},quote=${criterion.userQuote})"
            }
        }
        val startMillis = evaluation.fluency.audioStartMillis
        val endMillis = evaluation.fluency.audioEndMillis
        val durationMillis = evidence.audioDurationMillis
        if (startMillis != null && endMillis != null) {
            if (startMillis < 0L || startMillis >= endMillis || (durationMillis != null && endMillis > durationMillis)) {
                return "fluency_interval_invalid(start=$startMillis,end=$endMillis,duration=$durationMillis)"
            }
        } else if (startMillis != null || endMillis != null) {
            return "fluency_interval_partial(start=$startMillis,end=$endMillis)"
        }
        val expectedIds = evidence.requiredActions.map { it.requiredActionId }.toSet()
        if (evaluation.requiredActions.keys != expectedIds) {
            return "required_actions_keys_mismatch(expected=$expectedIds,actual=${evaluation.requiredActions.keys})"
        }
        for ((id, judgement) in evaluation.requiredActions) {
            val normalized = normalizeQuote(judgement.userQuote)
            if (judgement.isCompleted && (normalized.isEmpty() || userTurns.none { " $normalized " in " $it " })) {
                return "required_action_quote_mismatch(id=$id,quote=${judgement.userQuote})"
            }
        }
        return "unknown"
    }

    private fun normalizeQuote(text: String): String =
        text.lowercase(Locale.ROOT).replace(PUNCTUATION, "").trim().replace(WHITESPACE, " ")

    private fun describeOutcome(outcome: AssessmentOutcome): String =
        when (outcome) {
            is AssessmentOutcome.Evaluated -> "Evaluated(${outcome.result})"
            is AssessmentOutcome.InsufficientEvidence -> "InsufficientEvidence(${outcome.reason})"
        }
}

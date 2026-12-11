package com.project.speakmate.data.repository

import android.util.Log
import com.project.speakmate.BuildConfig
import com.project.speakmate.data.audio.AssessmentAudioFileProvider
import com.project.speakmate.data.audio.AssessmentAudioRecorder
import com.project.speakmate.data.remote.ai.GeminiAssessmentClient
import com.project.speakmate.data.remote.ai.GeminiConfig
import com.project.speakmate.domain.model.AssessmentEvidence
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.AssessmentOwnershipException
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.SpeakingAssessmentRepository
import com.project.speakmate.domain.rules.AssessmentRules
import java.io.IOException
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SpeakingAssessmentRepositoryImpl
@Inject
constructor(
    private val audioFiles: AssessmentAudioFileProvider,
    private val client: GeminiAssessmentClient,
    private val authRepository: AuthRepository,
    private val clock: Clock
) : SpeakingAssessmentRepository {
    override suspend fun evaluate(evidence: AssessmentEvidence): AssessmentOutcome =
        withContext(Dispatchers.IO) {
            val uid = requireOwner(evidence)
            val outcome =
                try {
                    evaluateEvidence(evidence)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (ownership: AssessmentOwnershipException) {
                    throw ownership
                } catch (failure: Exception) {
                    if (BuildConfig.DEBUG) {
                        Log.e(
                            GeminiConfig.GRADING_LOG_TAG,
                            "evaluate threw exception=${failure::class.java.name} message=${failure.message} " +
                                "returning=${InsufficientEvidenceReason.EVALUATION_FAILED}"
                        )
                    }
                    AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.EVALUATION_FAILED)
                }
            if (requireOwner(evidence) != uid) throw AssessmentOwnershipException()
            outcome
        }

    override suspend fun clearAudioEvidence(audioId: String): Unit =
        withContext(Dispatchers.IO) { audioFiles.deleteAudio(audioId) }

    private suspend fun evaluateEvidence(evidence: AssessmentEvidence): AssessmentOutcome {
        val problem = AssessmentRules.findEvidenceProblem(evidence)
        if (problem != null) {
            if (BuildConfig.DEBUG) {
                Log.w(GeminiConfig.GRADING_LOG_TAG, "evidenceProblem=$problem returning=$problem")
            }
            return AssessmentOutcome.InsufficientEvidence(problem)
        }
        if (isExpired(evidence)) {
            if (BuildConfig.DEBUG) {
                Log.w(GeminiConfig.GRADING_LOG_TAG, "evidenceExpiredBeforeCall returning=${InsufficientEvidenceReason.AUDIO_UNAVAILABLE}")
            }
            return unavailable()
        }
        val audioId = checkNotNull(evidence.assessmentAudioId)
        val file =
            audioFiles.getAudioFile(audioId) ?: run {
                if (BuildConfig.DEBUG) {
                    Log.w(GeminiConfig.GRADING_LOG_TAG, "audioFileMissing returning=${InsufficientEvidenceReason.AUDIO_UNAVAILABLE}")
                }
                return AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.AUDIO_UNAVAILABLE)
            }
        val wav =
            try {
                AssessmentAudioRecorder.getAudioBytes(file)
            } catch (failure: IOException) {
                if (BuildConfig.DEBUG) {
                    Log.w(
                        GeminiConfig.GRADING_LOG_TAG,
                        "audioReadFailed exception=${failure::class.java.name} message=${failure.message} " +
                            "returning=${InsufficientEvidenceReason.AUDIO_UNAVAILABLE}"
                    )
                }
                return AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.AUDIO_UNAVAILABLE)
            } ?: run {
                if (BuildConfig.DEBUG) {
                    Log.w(
                        GeminiConfig.GRADING_LOG_TAG,
                        "audioBytesInvalid fileLength=${file.length()} " +
                            "returning=${InsufficientEvidenceReason.AUDIO_UNAVAILABLE}"
                    )
                }
                return AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.AUDIO_UNAVAILABLE)
            }
        val evaluation = client.evaluate(evidence, wav)
        if (isExpired(evidence)) {
            if (BuildConfig.DEBUG) {
                Log.w(GeminiConfig.GRADING_LOG_TAG, "evidenceExpiredAfterCall returning=${InsufficientEvidenceReason.AUDIO_UNAVAILABLE}")
            }
            return unavailable()
        }
        val outcome = AssessmentRules.assess(evidence, evaluation)
        if (BuildConfig.DEBUG) {
            val rejection = AssessmentRules.findEvaluationRejection(evidence, evaluation)
            if (rejection != null) {
                Log.w(
                    GeminiConfig.GRADING_LOG_TAG,
                    "evaluationRejection=${rejection.name} returning=${InsufficientEvidenceReason.EVALUATION_INVALID}"
                )
            } else if (outcome is AssessmentOutcome.InsufficientEvidence) {
                Log.w(GeminiConfig.GRADING_LOG_TAG, "assessInsufficient returning=${outcome.reason}")
            } else if (outcome is AssessmentOutcome.Evaluated) {
                Log.d(GeminiConfig.GRADING_LOG_TAG, "assessEvaluated result=${outcome.result}")
            }
        }
        return outcome
    }

    private fun requireOwner(evidence: AssessmentEvidence): String {
        val uid = authRepository.getCurrentUserId() ?: throw AssessmentOwnershipException()
        if (evidence.userId != null && evidence.userId != uid) throw AssessmentOwnershipException()
        return uid
    }

    private fun isExpired(evidence: AssessmentEvidence): Boolean =
        evidence.expiresAtMillis?.let { clock.millis() >= it } == true

    private fun unavailable() = AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.AUDIO_UNAVAILABLE)
}

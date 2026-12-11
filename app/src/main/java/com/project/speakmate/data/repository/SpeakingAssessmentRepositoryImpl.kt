package com.project.speakmate.data.repository

import android.util.Log
import com.project.speakmate.BuildConfig
import com.project.speakmate.data.audio.AssessmentAudioFileProvider
import com.project.speakmate.data.remote.ai.GeminiAssessmentClient
import com.project.speakmate.data.remote.ai.GeminiConfig
import com.project.speakmate.domain.model.AssessmentEvidence
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.AssessmentOwnershipException
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.repository.AppLanguageRepository
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.SpeakingAssessmentRepository
import com.project.speakmate.domain.rules.AssessmentRules
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class SpeakingAssessmentRepositoryImpl
@Inject
constructor(
    private val audioFiles: AssessmentAudioFileProvider,
    private val client: GeminiAssessmentClient,
    private val authRepository: AuthRepository,
    private val languageRepository: AppLanguageRepository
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
                    logGrading(level = Log.ERROR) {
                        "evaluate threw exception=${failure::class.java.name} message=${failure.message} " +
                            "returning=${InsufficientEvidenceReason.EVALUATION_FAILED}"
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
            logGrading(level = Log.WARN) { "evidenceProblem=$problem returning=$problem" }
            return AssessmentOutcome.InsufficientEvidence(problem)
        }
        val audioId = checkNotNull(evidence.assessmentAudioId)
        val wav =
            audioFiles.getAudioBytes(audioId) ?: run {
                logGrading(level = Log.WARN) {
                    "audioUnavailable returning=${InsufficientEvidenceReason.AUDIO_UNAVAILABLE}"
                }
                return unavailable()
            }
        val feedbackLanguage = languageRepository.observeLanguage().first()
        val evaluation = client.evaluate(evidence.copy(feedbackLanguage = feedbackLanguage), wav)
        val outcome = AssessmentRules.assess(evidence, evaluation)
        logGrading(level = if (outcome is AssessmentOutcome.Evaluated) Log.DEBUG else Log.WARN) {
            when (outcome) {
                is AssessmentOutcome.Evaluated -> "assessEvaluated result=${outcome.result}"
                is AssessmentOutcome.InsufficientEvidence ->
                    if (outcome.reason == InsufficientEvidenceReason.EVALUATION_INVALID) {
                        val rejection = AssessmentRules.findEvaluationRejection(evidence, evaluation)
                        "evaluationRejection=${rejection?.name} returning=${outcome.reason}"
                    } else {
                        "assessInsufficient returning=${outcome.reason}"
                    }
            }
        }
        return outcome
    }

    private inline fun logGrading(level: Int = Log.DEBUG, message: () -> String) {
        if (!BuildConfig.DEBUG) return
        when (level) {
            Log.ERROR -> Log.e(GeminiConfig.GRADING_LOG_TAG, message())
            Log.WARN -> Log.w(GeminiConfig.GRADING_LOG_TAG, message())
            else -> Log.d(GeminiConfig.GRADING_LOG_TAG, message())
        }
    }

    private fun requireOwner(evidence: AssessmentEvidence): String {
        val uid = authRepository.getCurrentUserId() ?: throw AssessmentOwnershipException()
        if (evidence.userId != null && evidence.userId != uid) throw AssessmentOwnershipException()
        return uid
    }

    private fun unavailable() = AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.AUDIO_UNAVAILABLE)
}

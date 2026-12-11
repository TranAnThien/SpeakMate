package com.project.speakmate.domain.rules

import com.project.speakmate.domain.model.AssessmentEvidence
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.domain.model.EvaluationRejection
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.RequiredAction
import com.project.speakmate.domain.model.SenderType
import com.project.speakmate.domain.model.SpeakingCriteriaResult
import com.project.speakmate.domain.model.SpeakingEvaluation
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.User
import java.util.Locale

object AssessmentRules {
    private const val MIN_USER_WORDS = 20
    private const val MIN_USER_TURNS = 3
    private val WHITESPACE = Regex("\\s+")
    private val PUNCTUATION = Regex("\\p{P}+")
    private val FILLER_WORDS = setOf("uh", "um", "er", "erm", "ah", "hmm", "uhm")

    fun isResultAlreadySaved(
        profile: User,
        level: SpeakingLevel,
        assessedAtMillis: Long,
        criteria: SpeakingCriteriaResult
    ): Boolean =
        profile.level == level &&
            profile.lastAssessedAt?.time == assessedAtMillis &&
            profile.latestAssessmentCriteria == criteria

    fun calculateResult(
        criteria: SpeakingCriteriaResult,
        requiredActions: List<RequiredAction>,
        requiredActionResults: Map<String, Boolean>
    ): AssessmentResult {
        if (requiredActions.any { requiredActionResults[it.requiredActionId] != true }) return AssessmentResult.FAIL
        return criteria.calculateSpeakingResult()
    }

    fun findEvidenceProblem(evidence: AssessmentEvidence): InsufficientEvidenceReason? {
        if (evidence.callOutcome == CallOutcome.FAILED || evidence.failure != null) {
            return InsufficientEvidenceReason.CALL_FAILED
        }
        if (evidence.callOutcome == CallOutcome.CANCELLED || !evidence.hasUserSpeech) {
            return InsufficientEvidenceReason.NO_USER_SPEECH
        }
        val userTurns = getFinalUserTurns(evidence)
        if (userTurns.isEmpty()) return InsufficientEvidenceReason.TRANSCRIPT_UNAVAILABLE
        val wordCount = userTurns.sumOf { normalize(it).split(WHITESPACE).count(String::isNotBlank) }
        if (userTurns.size < MIN_USER_TURNS && wordCount < MIN_USER_WORDS) {
            return InsufficientEvidenceReason.NOT_ENOUGH_SPEECH
        }
        val durationMillis = evidence.audioDurationMillis
        if (evidence.assessmentAudioId.isNullOrBlank() || durationMillis == null || durationMillis <= 0L) {
            return InsufficientEvidenceReason.AUDIO_UNAVAILABLE
        }
        return null
    }

    fun findEvaluationProblem(
        evidence: AssessmentEvidence,
        evaluation: SpeakingEvaluation
    ): InsufficientEvidenceReason? =
        findEvaluationRejection(evidence = evidence, evaluation = evaluation)?.let {
            InsufficientEvidenceReason.EVALUATION_INVALID
        }

    fun findEvaluationRejection(
        evidence: AssessmentEvidence,
        evaluation: SpeakingEvaluation
    ): EvaluationRejection? {
        val userTurns = getFinalUserTurns(evidence).map(::normalize)
        val transcriptCriteria = listOf(evaluation.range, evaluation.accuracy, evaluation.interaction, evaluation.coherence)
        if (transcriptCriteria.any { !hasUserQuote(it.userQuote, userTurns) }) {
            return EvaluationRejection.CRITERION_QUOTE_MISMATCH
        }

        if (evaluation.requiredActions.keys != evidence.requiredActions.map { it.requiredActionId }.toSet()) {
            return EvaluationRejection.REQUIRED_ACTIONS_MISMATCH
        }

        if (evaluation.requiredActions.values.any { it.isCompleted && !hasUserQuote(it.userQuote, userTurns) }) {
            return EvaluationRejection.REQUIRED_ACTION_QUOTE_MISMATCH
        }

        return null
    }

    fun assess(evidence: AssessmentEvidence, evaluation: SpeakingEvaluation): AssessmentOutcome {
        val evidenceProblem = findEvidenceProblem(evidence)
        if (evidenceProblem != null) return AssessmentOutcome.InsufficientEvidence(evidenceProblem)
        val evaluationProblem = findEvaluationProblem(evidence, evaluation)
        if (evaluationProblem != null) return AssessmentOutcome.InsufficientEvidence(evaluationProblem)
        val criteria = SpeakingCriteriaResult(
            rangeMet = evaluation.range.isMet,
            accuracyMet = evaluation.accuracy.isMet,
            fluencyMet = evaluation.fluency.isMet,
            interactionMet = evaluation.interaction.isMet,
            coherenceMet = evaluation.coherence.isMet
        )
        val requiredActionResults = evaluation.requiredActions.mapValues { it.value.isCompleted }
        return AssessmentOutcome.Evaluated(
            result = calculateResult(criteria, evidence.requiredActions, requiredActionResults),
            criteria = criteria,
            requiredActionResults = requiredActionResults,
            evaluation = normalizeFluencyInterval(evaluation, evidence.audioDurationMillis)
        )
    }

    private fun normalizeFluencyInterval(evaluation: SpeakingEvaluation, durationMillis: Long?): SpeakingEvaluation {
        val startMillis = evaluation.fluency.audioStartMillis
        val endMillis = evaluation.fluency.audioEndMillis
        if (startMillis == null && endMillis == null) return evaluation
        val clampedEndMillis = if (durationMillis != null && endMillis != null) minOf(endMillis, durationMillis) else endMillis
        val isValid = startMillis != null && clampedEndMillis != null && startMillis >= 0L && startMillis < clampedEndMillis
        val fluency =
            if (isValid) evaluation.fluency.copy(audioEndMillis = clampedEndMillis)
            else evaluation.fluency.copy(audioStartMillis = null, audioEndMillis = null)
        return evaluation.copy(fluency = fluency)
    }

    private fun getFinalUserTurns(evidence: AssessmentEvidence): List<String> = evidence.transcript
        .filter { it.senderType == SenderType.USER && it.isFinal && it.content.isNotBlank() }
        .map { it.content }

    private fun hasUserQuote(quote: String, userTurns: List<String>): Boolean {
        val normalizedQuote = normalizeSpokenWords(quote)
        return normalizedQuote.isNotEmpty() && userTurns.any { " $normalizedQuote " in " ${normalizeSpokenWords(it)} " }
    }

    private fun normalizeSpokenWords(text: String): String =
        normalize(text)
            .split(" ")
            .filter { it.isNotEmpty() && it !in FILLER_WORDS }
            .fold(mutableListOf<String>()) { words, word -> words.apply { if (lastOrNull() != word) add(word) } }
            .joinToString(" ")

    private fun normalize(text: String): String =
        text.lowercase(Locale.ROOT).replace(PUNCTUATION, "").trim().replace(WHITESPACE, " ")
}


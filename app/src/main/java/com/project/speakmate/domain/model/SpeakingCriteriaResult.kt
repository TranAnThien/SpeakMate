package com.project.speakmate.domain.model

data class SpeakingCriteriaResult(
    val rangeMet: Boolean,
    val accuracyMet: Boolean,
    val fluencyMet: Boolean,
    val interactionMet: Boolean,
    val coherenceMet: Boolean
) {
    companion object {
        const val PASS_MIN_MET_COUNT = 4
        const val PARTIAL_MET_COUNT = 3
        const val CRITERIA_COUNT = 5
    }

    fun calculateSpeakingResult(): AssessmentResult {
        val metCount = listOf(rangeMet, accuracyMet, fluencyMet, interactionMet, coherenceMet).count { it }
        return when {
            metCount >= PASS_MIN_MET_COUNT -> AssessmentResult.PASS
            metCount == PARTIAL_MET_COUNT -> AssessmentResult.PARTIAL
            else -> AssessmentResult.FAIL
        }
    }
}
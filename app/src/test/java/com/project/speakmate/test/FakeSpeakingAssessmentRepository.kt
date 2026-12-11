package com.project.speakmate.test

import com.project.speakmate.data.session.PracticeCompletionTestFixtures
import com.project.speakmate.domain.model.AssessmentEvidence
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.repository.SpeakingAssessmentRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred

class FakeSpeakingAssessmentRepository(
    var outcome: AssessmentOutcome = PracticeCompletionTestFixtures.evaluated()
) : SpeakingAssessmentRepository {
    var evaluations = 0
    var cancelledEvaluations = 0
    var failure: Exception? = null
    var gate: CompletableDeferred<Unit>? = null
    var clearGate: CompletableDeferred<Unit>? = null
    val evidence = mutableListOf<AssessmentEvidence>()
    val clearedAudioIds = mutableListOf<String>()

    override suspend fun evaluate(evidence: AssessmentEvidence): AssessmentOutcome {
        evaluations++
        this.evidence += evidence
        try {
            gate?.await()
        } catch (cancelled: CancellationException) {
            cancelledEvaluations++
            throw cancelled
        }
        val exception = failure
        if (exception != null) throw exception
        return outcome
    }

    override suspend fun clearAudioEvidence(audioId: String) {
        clearGate?.await()
        clearedAudioIds += audioId
    }
}

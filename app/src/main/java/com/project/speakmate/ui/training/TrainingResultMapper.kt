package com.project.speakmate.ui.training

import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeAttempt
import com.project.speakmate.domain.model.PracticeCompletion
import com.project.speakmate.ui.components.assessment.AssessmentCriterionType
import com.project.speakmate.ui.training.state.GoalAssessmentPresentation
import com.project.speakmate.ui.training.state.UnitResultActionUiState
import com.project.speakmate.ui.training.state.UnitResultCriterionUiState
import com.project.speakmate.ui.training.state.UnitResultEvaluation
import com.project.speakmate.ui.training.state.UnitResultPresentation
import com.project.speakmate.utils.extension.defaultEmpty

object TrainingResultMapper {
    fun toUnitPresentation(attempt: PracticeAttempt): UnitResultPresentation =
        when (attempt.result) {
            AssessmentResult.PASS -> UnitResultPresentation.PASS
            AssessmentResult.PARTIAL -> UnitResultPresentation.PARTIAL
            AssessmentResult.FAIL ->
                if (attempt.requiredActionResults.containsValue(false)) UnitResultPresentation.FAIL_REQUIRED_ACTION
                else UnitResultPresentation.FAIL_CRITERIA
            null -> UnitResultPresentation.INSUFFICIENT_EVIDENCE
        }

    fun toGoalPresentation(attempt: PracticeAttempt): GoalAssessmentPresentation =
        when (attempt.result) {
            AssessmentResult.PASS -> GoalAssessmentPresentation.PASSED
            AssessmentResult.PARTIAL -> GoalAssessmentPresentation.PARTIAL
            AssessmentResult.FAIL ->
                if (attempt.requiredActionResults.containsValue(false)) GoalAssessmentPresentation.FAIL_REQUIRED_ACTION
                else GoalAssessmentPresentation.FAIL_CRITERIA
            null -> GoalAssessmentPresentation.INSUFFICIENT_EVIDENCE
        }

    fun toRequiredActions(completion: PracticeCompletion): List<UnitResultActionUiState> =
        completion.training?.requiredActions.defaultEmpty().map { action ->
            UnitResultActionUiState(
                id = action.requiredActionId,
                text = action.description,
                evaluation = evaluation(completion.attempt.requiredActionResults[action.requiredActionId])
            )
        }

    fun toFeedback(completion: PracticeCompletion): String =
        if (completion.outcome is AssessmentOutcome.Evaluated) completion.attempt.feedbackSummary.defaultEmpty()
        else ""

    fun toInsufficientReason(completion: PracticeCompletion): InsufficientEvidenceReason? =
        (completion.outcome as? AssessmentOutcome.InsufficientEvidence)?.reason

    fun toCriteria(outcome: AssessmentOutcome.Evaluated?): List<UnitResultCriterionUiState> =
        AssessmentCriterionType.entries.map { type ->
            val (passed, feedback) =
                when (type) {
                    AssessmentCriterionType.RANGE ->
                        outcome?.criteria?.rangeMet to outcome?.evaluation?.range?.feedback
                    AssessmentCriterionType.ACCURACY ->
                        outcome?.criteria?.accuracyMet to outcome?.evaluation?.accuracy?.feedback
                    AssessmentCriterionType.FLUENCY ->
                        outcome?.criteria?.fluencyMet to outcome?.evaluation?.fluency?.feedback
                    AssessmentCriterionType.INTERACTION ->
                        outcome?.criteria?.interactionMet to outcome?.evaluation?.interaction?.feedback
                    AssessmentCriterionType.COHERENCE ->
                        outcome?.criteria?.coherenceMet to outcome?.evaluation?.coherence?.feedback
                }
            UnitResultCriterionUiState(
                id = type.name,
                description = feedback.defaultEmpty(),
                evaluation = evaluation(passed),
                criterion = type
            )
        }

    private fun evaluation(isMet: Boolean?): UnitResultEvaluation =
        when (isMet) {
            true -> UnitResultEvaluation.PASSED
            false -> UnitResultEvaluation.NOT_PASSED
            null -> UnitResultEvaluation.NOT_EVALUATED
        }
}

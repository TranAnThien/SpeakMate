package com.project.speakmate.ui.training.state

import androidx.compose.runtime.Immutable
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.rules.PracticeSaveRetryRules

@Immutable
data class GoalAssessmentResultUiState(
    val presentation: GoalAssessmentPresentation = GoalAssessmentPresentation.PROCESSING,
    val feedback: String = "",
    val nextGoalId: String? = null,
    val nextGoalTitle: String = "",
    val level: SpeakingLevel = SpeakingLevel.NOT_ASSESSED,
    val goalCount: Int = 0,
    val isReadingProgress: Boolean = false,
    val isSaved: Boolean = false,
    val isReplay: Boolean = false,
    val isSaveFailed: Boolean = false,
    val isSaving: Boolean = false,
    val isUnavailable: Boolean = false,
    val hasLoadError: Boolean = false,
    val isAwaitingGrading: Boolean = false,
    val saveFailure: PracticeSaveFailure? = null,
    val insufficientReason: InsufficientEvidenceReason? = null,
    val resultActions: List<UnitResultActionUiState> = emptyList(),
    val criteria: List<UnitResultCriterionUiState> = emptyList()
) {
    val canContinue: Boolean
        get() = !hasLoadError && !isSaving && !isReadingProgress &&
            (isSaved || (isSaveFailed && canRetrySave))

    val passedCriteriaCount: Int
        get() = criteria.count { it.evaluation == UnitResultEvaluation.PASSED }

    val completedActionCount: Int
        get() = resultActions.count { it.evaluation == UnitResultEvaluation.PASSED }

    val canRetrySave: Boolean
        get() = saveFailure?.let(PracticeSaveRetryRules::canRetry) != false
}

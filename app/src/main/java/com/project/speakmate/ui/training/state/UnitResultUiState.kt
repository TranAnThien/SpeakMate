package com.project.speakmate.ui.training.state

import androidx.compose.runtime.Immutable
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.utils.extension.canRetrySave

@Immutable
data class UnitResultUiState(
    val presentation: UnitResultPresentation = UnitResultPresentation.PROCESSING,
    val feedback: String = "",
    val requiredActions: List<UnitResultActionUiState> = emptyList(),
    val criteria: List<UnitResultCriterionUiState> = emptyList(),
    val saveFailed: Boolean = false,
    val isSaving: Boolean = false,
    val isUnavailable: Boolean = false,
    val isSaved: Boolean = false,
    val isReplay: Boolean = false,
    val isAwaitingGrading: Boolean = false,
    val isRetryingGrading: Boolean = false,
    val isEvidenceExpired: Boolean = false,
    val retryCountdownSeconds: Int? = null,
    val progressReadError: Boolean = false,
    val isDetailVisible: Boolean = false,
    val saveFailure: PracticeSaveFailure? = null,
    val insufficientReason: InsufficientEvidenceReason? = null,
    val isLastUnit: Boolean = false,
    val nextStep: UnitResultNextStep? = null
) {
    val passedCriteriaCount: Int
        get() = criteria.count { it.evaluation == UnitResultEvaluation.PASSED }

    val canRetrySave: Boolean
        get() = saveFailure.canRetrySave()
}

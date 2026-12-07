package com.project.speakmate.ui.training.state

import androidx.compose.runtime.Immutable

enum class ResultOutcome {
    Pass,
    Partial,
    FailRequiredAction,
    FailCriteria,
    InsufficientEvidence,
}

enum class ActionCheckStatus { Done, NotDone, NotEvaluated }

enum class CriterionStatus { Pass, Fail, Pending }

@Immutable
data class RequiredActionResultUi(
    val id: String,
    val title: String,
    val status: ActionCheckStatus,
    val customDescription: String? = null,
)

@Immutable
data class SpeakingCriterionResultUi(
    val id: String,
    val name: String,
    val description: String,
    val status: CriterionStatus,
)

enum class SaveStatusKind {
    Saving,
    Saved,
    SaveErrorRetryable,
    AutoRetryCountdown,
    PermissionDenied,
    Conflict,
    InvalidPayload,
    SavedButProgressReadError,
}

sealed interface LessonResultUiState {
    data object Grading : LessonResultUiState

    data class GradingPending(
        val pillLabel: String = "Chờ quyết định",
        val title: String = "Phiên đang chờ quyết định",
        val body: String =
            "Có lỗi kỹ thuật khi chấm. Bạn có thể thử chấm lại bằng bản ghi còn hạn hoặc lưu phiên chưa đánh giá.",
    ) : LessonResultUiState

    data object GradingRetrying : LessonResultUiState

    data object EvidenceExpired : LessonResultUiState

    data object Unavailable : LessonResultUiState

    data class SaveFlow(
        val scoreHeadline: String,
        val isPassOutcome: Boolean,
        val statusKind: SaveStatusKind,
        val statusTitle: String,
        val statusBody: String,
        val countdownSeconds: Int? = null,
        val actionsSectionTitle: String = "",
        val requiredActions: List<RequiredActionResultUi> = emptyList(),
        val criteriaSectionTitle: String = "",
        val criteria: List<SpeakingCriterionResultUi> = emptyList(),
        val primaryCtaLabel: String? = null,
    ) : LessonResultUiState

    data class Detail(
        val outcome: ResultOutcome,
        val headerTitle: String,
        val headerMessage: String,
        val actionsSectionTitle: String,
        val requiredActions: List<RequiredActionResultUi>,
        val criteriaSectionTitle: String,
        val criteria: List<SpeakingCriterionResultUi>,
        val primaryCtaLabel: String,
        val secondaryCtaLabel: String,
    ) : LessonResultUiState
}

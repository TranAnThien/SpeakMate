package com.project.speakmate.ui.training

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.project.speakmate.R
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.ui.components.assessment.AssessmentCriterionType
import com.project.speakmate.ui.components.assessment.insufficientEvidenceDescriptionRes
import com.project.speakmate.ui.components.assessment.practiceSaveFailureText
import com.project.speakmate.ui.training.state.ActionCheckStatus
import com.project.speakmate.ui.training.state.CriterionStatus
import com.project.speakmate.ui.training.state.LessonResultUiState
import com.project.speakmate.ui.training.state.RequiredActionResultUi
import com.project.speakmate.ui.training.state.ResultOutcome
import com.project.speakmate.ui.training.state.SaveStatusKind
import com.project.speakmate.ui.training.state.SpeakingCriterionResultUi
import com.project.speakmate.ui.training.state.UnitResultEvaluation
import com.project.speakmate.ui.training.state.UnitResultPresentation
import com.project.speakmate.ui.training.state.UnitResultUiState

@Composable
fun UnitResultRoute(
    onBack: () -> Unit,
    onContinuePath: () -> Unit,
    onReplayUnit: () -> Unit,
    onRetryUnit: () -> Unit,
    onReviewLesson: () -> Unit,
    onOpenHistory: () -> Unit = onContinuePath,
    modifier: Modifier = Modifier,
    viewModel: UnitResultViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resolvedFeedback = resolveFeedback(state)
    val lessonState = mapToLessonResultUiState(state, resolvedFeedback)

    val onPrimaryClick: () -> Unit = when (lessonState) {
        LessonResultUiState.Grading -> ({})
        is LessonResultUiState.GradingPending -> viewModel::retryGrading
        LessonResultUiState.GradingRetrying -> ({})
        LessonResultUiState.EvidenceExpired -> viewModel::acknowledgeExpired
        LessonResultUiState.Unavailable -> onReviewLesson
        is LessonResultUiState.SaveFlow -> when (lessonState.statusKind) {
            SaveStatusKind.Saving -> ({})
            SaveStatusKind.Saved -> viewModel::showDetail
            SaveStatusKind.SaveErrorRetryable,
            SaveStatusKind.AutoRetryCountdown -> viewModel::retrySave
            SaveStatusKind.PermissionDenied,
            SaveStatusKind.Conflict,
            SaveStatusKind.InvalidPayload -> onOpenHistory
            SaveStatusKind.SavedButProgressReadError -> viewModel::retry
        }
        is LessonResultUiState.Detail ->
            if (lessonState.outcome == ResultOutcome.Pass) onContinuePath else onRetryUnit
    }

    val onSecondaryClick: () -> Unit = when (lessonState) {
        LessonResultUiState.Grading -> onContinuePath
        is LessonResultUiState.GradingPending -> viewModel::saveUnassessed
        LessonResultUiState.GradingRetrying -> onOpenHistory
        LessonResultUiState.EvidenceExpired -> onContinuePath
        LessonResultUiState.Unavailable -> onContinuePath
        is LessonResultUiState.SaveFlow -> when (lessonState.statusKind) {
            SaveStatusKind.SaveErrorRetryable,
            SaveStatusKind.AutoRetryCountdown -> onOpenHistory
            else -> onContinuePath
        }
        is LessonResultUiState.Detail ->
            if (lessonState.outcome == ResultOutcome.Pass) onReplayUnit else onReviewLesson
    }

    val onBackClick: () -> Unit = when (lessonState) {
        is LessonResultUiState.Detail -> viewModel::hideDetail
        else -> onBack
    }

    LessonResultScreen(
        uiState = lessonState,
        onBackClick = onBackClick,
        onPrimaryClick = onPrimaryClick,
        onSecondaryClick = onSecondaryClick,
        modifier = modifier,
    )
}

@Composable
private fun mapToLessonResultUiState(
    state: UnitResultUiState,
    resolvedFeedback: String,
): LessonResultUiState {
    if (state.isUnavailable) return LessonResultUiState.Unavailable
    if (state.isEvidenceExpired) return LessonResultUiState.EvidenceExpired
    if (state.isRetryingGrading) return LessonResultUiState.GradingRetrying
    if (state.isAwaitingGrading) {
        val pendingBody =
            if (state.insufficientReason == InsufficientEvidenceReason.EVALUATION_INVALID) {
                "Chưa nhận đủ kết quả cho các yêu cầu giao tiếp. Bạn có thể chấm lại hoặc lưu phiên chưa đánh giá."
            } else {
                "Có lỗi kỹ thuật khi chấm. Bạn có thể thử chấm lại bằng bản ghi còn hạn hoặc lưu phiên chưa đánh giá."
            }
        return LessonResultUiState.GradingPending(body = pendingBody)
    }
    if (state.presentation == UnitResultPresentation.PROCESSING) return LessonResultUiState.Grading

    if (state.isDetailVisible && state.isSaved && !state.progressReadError) {
        return mapToDetailState(state, resolvedFeedback)
    }

    val scoreHeadline = when (state.presentation) {
        UnitResultPresentation.PASS ->
            stringResource(R.string.unit_result_passed_criteria, state.passedCriteriaCount, state.criteria.size)
        UnitResultPresentation.PARTIAL -> stringResource(R.string.unit_result_partial)
        UnitResultPresentation.FAIL_REQUIRED_ACTION -> stringResource(R.string.unit_result_missing_action)
        UnitResultPresentation.FAIL_CRITERIA -> stringResource(R.string.placement_not_passed)
        else -> stringResource(R.string.unit_result_insufficient)
    }

    val statusKind = when {
        state.progressReadError -> SaveStatusKind.SavedButProgressReadError
        state.saveFailed && !state.isSaving -> when {
            state.retryCountdownSeconds != null && state.canRetrySave -> SaveStatusKind.AutoRetryCountdown
            state.saveFailure == PracticeSaveFailure.ACCESS_DENIED -> SaveStatusKind.PermissionDenied
            state.saveFailure == PracticeSaveFailure.CONFLICT -> SaveStatusKind.Conflict
            state.saveFailure == PracticeSaveFailure.INVALID_COMPLETION -> SaveStatusKind.InvalidPayload
            else -> SaveStatusKind.SaveErrorRetryable
        }
        state.isSaved -> SaveStatusKind.Saved
        else -> SaveStatusKind.Saving
    }

    val statusTitle = when (statusKind) {
        SaveStatusKind.Saving -> stringResource(R.string.unit_result_awaiting_save)
        SaveStatusKind.Saved -> stringResource(
            if (state.isReplay) R.string.unit_result_replay_saved_status else R.string.practice_summary_saved_status
        )
        SaveStatusKind.SaveErrorRetryable -> stringResource(R.string.unit_result_save_unconfirmed)
        SaveStatusKind.AutoRetryCountdown ->
            "Đã có mạng · Tự động lưu sau ${state.retryCountdownSeconds} giây"
        SaveStatusKind.PermissionDenied -> "Không có quyền lưu kết quả"
        SaveStatusKind.Conflict -> "Xung đột dữ liệu lưu"
        SaveStatusKind.InvalidPayload -> "Dữ liệu kết quả không hợp lệ"
        SaveStatusKind.SavedButProgressReadError -> "Đã lưu nhưng chưa tải được tiến độ"
    }

    val statusBody = when (statusKind) {
        SaveStatusKind.AutoRetryCountdown -> resolvedFeedback
        SaveStatusKind.SavedButProgressReadError ->
            "Kết quả bài học đã được lưu thành công. Hãy tải lại tiến độ để cập nhật bài tiếp theo."
        else -> resolvedFeedback
    }

    val isInsufficient = state.presentation == UnitResultPresentation.INSUFFICIENT_EVIDENCE
    val actionsSectionTitle = if (isInsufficient) {
        "Yêu cầu giao tiếp · chưa đánh giá"
    } else {
        stringResource(
            R.string.unit_result_communication_heading,
            state.requiredActions.count { it.evaluation == UnitResultEvaluation.PASSED },
            state.requiredActions.size,
        )
    }

    val criteriaSectionTitle = if (isInsufficient) {
        "Tiêu chí nói · chưa đánh giá"
    } else {
        stringResource(R.string.unit_result_speaking_criteria_heading, state.passedCriteriaCount)
    }

    val primaryCtaLabel =
        if (statusKind == SaveStatusKind.Saving && state.presentation != UnitResultPresentation.PASS) {
            "Luyện lại"
        } else {
            null
        }

    return LessonResultUiState.SaveFlow(
        scoreHeadline = scoreHeadline,
        isPassOutcome = state.presentation == UnitResultPresentation.PASS,
        statusKind = statusKind,
        statusTitle = statusTitle,
        statusBody = statusBody,
        countdownSeconds = state.retryCountdownSeconds,
        actionsSectionTitle = actionsSectionTitle,
        requiredActions = mapRequiredActions(state),
        criteriaSectionTitle = criteriaSectionTitle,
        criteria = mapCriteria(state),
        primaryCtaLabel = primaryCtaLabel,
    )
}

@Composable
private fun mapRequiredActions(state: UnitResultUiState): List<RequiredActionResultUi> {
    val unassessedCustomDesc = when (state.insufficientReason) {
        InsufficientEvidenceReason.NOT_ENOUGH_SPEECH,
        InsufficientEvidenceReason.NO_USER_SPEECH,
        InsufficientEvidenceReason.CALL_FAILED -> "Cuộc gọi kết thúc trước khi tới bước này"
        else -> null
    }
    return state.requiredActions.mapIndexed { index, action ->
        val status = when (action.evaluation) {
            UnitResultEvaluation.PASSED -> ActionCheckStatus.Done
            UnitResultEvaluation.NOT_PASSED -> ActionCheckStatus.NotDone
            UnitResultEvaluation.NOT_EVALUATED -> ActionCheckStatus.NotEvaluated
        }
        RequiredActionResultUi(
            id = "${index}_${action.id}",
            title = action.text,
            status = status,
            customDescription = if (status == ActionCheckStatus.NotEvaluated) unassessedCustomDesc else null,
        )
    }
}

@Composable
private fun mapCriteria(state: UnitResultUiState): List<SpeakingCriterionResultUi> =
    state.criteria.map { criterion ->
        val title = stringResource(
            when (criterion.criterion) {
                AssessmentCriterionType.RANGE -> R.string.unit_result_criterion_range_title
                AssessmentCriterionType.ACCURACY -> R.string.unit_result_criterion_accuracy_title
                AssessmentCriterionType.FLUENCY -> R.string.unit_result_criterion_fluency_title
                AssessmentCriterionType.INTERACTION -> R.string.unit_result_criterion_interaction_title
                AssessmentCriterionType.COHERENCE -> R.string.unit_result_criterion_coherence_title
            }
        )
        val desc = criterion.description.ifBlank {
            when (criterion.evaluation) {
                UnitResultEvaluation.PASSED -> stringResource(R.string.placement_criterion_met_feedback)
                UnitResultEvaluation.NOT_PASSED -> stringResource(R.string.placement_criterion_unmet_feedback)
                UnitResultEvaluation.NOT_EVALUATED ->
                    if (state.insufficientReason == InsufficientEvidenceReason.NOT_ENOUGH_SPEECH ||
                        state.insufficientReason == InsufficientEvidenceReason.NO_USER_SPEECH
                    ) {
                        "Chưa đủ lượt nói để chấm"
                    } else {
                        stringResource(R.string.unit_result_criterion_unknown)
                    }
            }
        }
        SpeakingCriterionResultUi(
            id = criterion.id,
            name = title,
            description = desc,
            status = when (criterion.evaluation) {
                UnitResultEvaluation.PASSED -> CriterionStatus.Pass
                UnitResultEvaluation.NOT_PASSED -> CriterionStatus.Fail
                UnitResultEvaluation.NOT_EVALUATED -> CriterionStatus.Pending
            },
        )
    }

@Composable
private fun mapToDetailState(
    state: UnitResultUiState,
    resolvedFeedback: String,
): LessonResultUiState.Detail {
    val outcome = when (state.presentation) {
        UnitResultPresentation.PASS -> ResultOutcome.Pass
        UnitResultPresentation.PARTIAL -> ResultOutcome.Partial
        UnitResultPresentation.FAIL_REQUIRED_ACTION -> ResultOutcome.FailRequiredAction
        UnitResultPresentation.FAIL_CRITERIA -> ResultOutcome.FailCriteria
        else -> ResultOutcome.InsufficientEvidence
    }

    val headerTitle = when (outcome) {
        ResultOutcome.Pass ->
            stringResource(R.string.unit_result_passed_criteria, state.passedCriteriaCount, state.criteria.size)
        ResultOutcome.Partial -> stringResource(R.string.unit_result_partial)
        ResultOutcome.FailRequiredAction -> stringResource(R.string.unit_result_missing_action)
        ResultOutcome.FailCriteria -> stringResource(R.string.placement_not_passed)
        ResultOutcome.InsufficientEvidence -> stringResource(R.string.unit_result_insufficient)
    }

    val actionsSectionTitle = stringResource(
        R.string.unit_result_communication_heading,
        state.requiredActions.count { it.evaluation == UnitResultEvaluation.PASSED },
        state.requiredActions.size,
    )

    val criteriaSectionTitle = if (state.presentation == UnitResultPresentation.INSUFFICIENT_EVIDENCE) {
        stringResource(R.string.unit_result_insufficient_criteria_heading)
    } else {
        stringResource(R.string.unit_result_speaking_criteria_heading, state.passedCriteriaCount)
    }

    val mappedActions = mapRequiredActions(state)
    val mappedCriteria = mapCriteria(state)

    val primaryCtaLabel = stringResource(
        when {
            outcome == ResultOutcome.Pass && state.isReplay -> R.string.goal_assessment_return_to_path
            outcome == ResultOutcome.Pass && state.isLastUnit -> R.string.unit_result_enter_goal_assessment
            outcome == ResultOutcome.Pass -> R.string.home_continue_path
            else -> R.string.unit_result_retry
        }
    )

    val secondaryCtaLabel = stringResource(
        if (outcome == ResultOutcome.Pass) R.string.unit_result_replay else R.string.unit_result_review
    )

    return LessonResultUiState.Detail(
        outcome = outcome,
        headerTitle = headerTitle,
        headerMessage = resolvedFeedback,
        actionsSectionTitle = actionsSectionTitle,
        requiredActions = mappedActions,
        criteriaSectionTitle = criteriaSectionTitle,
        criteria = mappedCriteria,
        primaryCtaLabel = primaryCtaLabel,
        secondaryCtaLabel = secondaryCtaLabel,
    )
}

@Composable
private fun resolveFeedback(state: UnitResultUiState): String {
    val explanation =
        if (state.presentation == UnitResultPresentation.PROCESSING && state.scenarioDescription.isNotBlank()) {
            state.scenarioDescription
        } else stringResource(
            when {
                state.isSaving -> R.string.assessment_result_saving
                state.isUnavailable -> R.string.unit_result_unavailable
                state.isReplay && state.presentation == UnitResultPresentation.PROCESSING ->
                    R.string.unit_result_replay_processing_explanation
                state.presentation == UnitResultPresentation.PROCESSING -> R.string.unit_result_processing_explanation
                state.presentation == UnitResultPresentation.INSUFFICIENT_EVIDENCE ->
                    insufficientEvidenceDescriptionRes(
                        reason = state.insufficientReason,
                        fallbackRes = R.string.unit_result_insufficient_explanation,
                        isSavedUnassessed = true
                    )
                state.presentation == UnitResultPresentation.FAIL_REQUIRED_ACTION ->
                    R.string.unit_result_runtime_required_action
                else -> R.string.unit_result_runtime_criteria
            },
            state.passedCriteriaCount
        )
    val fallbackFeedback =
        stringResource(
            when (state.presentation) {
                UnitResultPresentation.PASS ->
                    if (!state.isSaved) R.string.assessment_graded_pending_feedback
                    else R.string.unit_result_pass_feedback
                UnitResultPresentation.INSUFFICIENT_EVIDENCE -> R.string.unit_result_insufficient_feedback
                else -> R.string.unit_result_partial_feedback
            }
        )
    val saveFailed = practiceSaveFailureText(state.saveFailure)
    return when {
        state.saveFailed && !state.isSaving -> when (state.saveFailure) {
            PracticeSaveFailure.NETWORK, PracticeSaveFailure.UNKNOWN, null ->
                stringResource(
                    when {
                        state.isReplay && state.presentation == UnitResultPresentation.PASS ->
                            R.string.unit_result_replay_retry_save_description
                        state.isLastUnit && state.presentation == UnitResultPresentation.PASS ->
                            R.string.unit_result_goal_retry_save_description
                        else -> R.string.unit_result_retry_save_description
                    }
                )
            else -> saveFailed
        }
        !state.isSaved && !state.isUnavailable && state.presentation != UnitResultPresentation.PROCESSING ->
            stringResource(
                when {
                    state.isReplay && state.presentation == UnitResultPresentation.PASS ->
                        R.string.unit_result_replay_awaiting_save
                    state.isLastUnit && state.presentation == UnitResultPresentation.PASS ->
                        R.string.unit_result_goal_awaiting_save
                    else -> R.string.assessment_graded_pending_feedback
                }
            )
        state.isReplay && state.isSaved && state.presentation == UnitResultPresentation.PASS ->
            if (state.currentGoalAssessmentTitle.isNotBlank()) {
                stringResource(
                    R.string.unit_result_replay_current_goal_assessment,
                    state.currentGoalAssessmentTitle
                )
            } else if (state.currentUnitNumber > 0 && state.currentUnitTitle.isNotBlank()) {
                stringResource(
                    R.string.unit_result_replay_current_unit,
                    state.currentUnitNumber,
                    state.currentUnitTitle
                )
            } else stringResource(R.string.unit_result_replay_notice)
        state.openedUnitNumber > 0 && state.openedUnitTitle.isNotBlank() &&
            state.openedUnitGoalTitle.isNotBlank() -> stringResource(
                R.string.unit_result_next_unit_opened,
                state.passedCriteriaCount,
                state.criteria.size,
                state.openedUnitNumber,
                state.openedUnitTitle,
                state.openedUnitGoalTitle
            )
        state.openedGoalAssessmentTitle.isNotBlank() && state.completedUnitCount > 0 -> stringResource(
            R.string.unit_result_goal_units_completed,
            state.completedUnitCount,
            state.openedGoalAssessmentTitle
        )
        state.openedGoalAssessmentTitle.isNotBlank() -> stringResource(
            R.string.unit_result_goal_assessment_opened,
            state.openedGoalAssessmentTitle
        )
        state.isUnavailable || state.presentation == UnitResultPresentation.INSUFFICIENT_EVIDENCE -> explanation
        else -> state.feedback.ifBlank { fallbackFeedback }
    }
}

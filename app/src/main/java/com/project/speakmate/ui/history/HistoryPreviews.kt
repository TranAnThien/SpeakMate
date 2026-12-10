package com.project.speakmate.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.project.speakmate.domain.model.HistoryReadFailure
import com.project.speakmate.domain.model.PracticeCompletionStatus
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.domain.model.PracticeType
import com.project.speakmate.domain.model.SenderType
import com.project.speakmate.ui.components.assessment.AssessmentCriterionType
import com.project.speakmate.ui.components.assessment.AssessmentCriterionUiState
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiState
import com.project.speakmate.ui.history.components.HistoryPendingDiscardDialog
import com.project.speakmate.ui.history.state.HistoryGroupUiState
import com.project.speakmate.ui.history.state.HistoryPendingSessionUiState
import com.project.speakmate.ui.history.state.HistoryPresentation
import com.project.speakmate.ui.history.state.HistoryResultPresentation
import com.project.speakmate.ui.history.state.HistorySessionUiState
import com.project.speakmate.ui.history.state.HistoryUiState
import com.project.speakmate.ui.history.state.SessionActionUiState
import com.project.speakmate.ui.history.state.SessionDetailPresentation
import com.project.speakmate.ui.history.state.SessionDetailUiState
import com.project.speakmate.ui.theme.SpeakMateTheme
import com.project.speakmate.utils.AppConstant

private object HistoryPreviewFixtures {
    private val now = System.currentTimeMillis()
    private val yesterday = now - 86_400_000L

    val filters = HistoryUiMapper.defaultFilters()

    val groups = listOf(
        HistoryGroupUiState(
            id = "today",
            startedAtMillis = now,
            sessions = listOf(
                HistorySessionUiState(
                    id = "s1",
                    title = "Điều chỉnh đơn gọi món",
                    result = HistoryResultPresentation.PASSED,
                    practiceType = PracticeType.TRAINING_UNIT,
                    duration = "05:00",
                    startedAtMillis = now
                ),
                HistorySessionUiState(
                    id = "s2",
                    title = "Quán cà phê",
                    result = HistoryResultPresentation.COMPLETED,
                    practiceType = PracticeType.FREE_PRACTICE,
                    duration = "03:20",
                    startedAtMillis = now - 3_600_000L
                )
            )
        ),
        HistoryGroupUiState(
            id = "yesterday",
            startedAtMillis = yesterday,
            sessions = listOf(
                HistorySessionUiState(
                    id = "s3",
                    title = "Đặt phòng khách sạn",
                    result = HistoryResultPresentation.PARTIAL,
                    practiceType = PracticeType.GOAL_ASSESSMENT,
                    duration = "06:15",
                    startedAtMillis = yesterday
                )
            )
        )
    )

    val pending = listOf(
        HistoryPendingSessionUiState(
            id = "p1",
            title = "Văn phòng",
            practiceType = PracticeType.FREE_PRACTICE,
            startedAtMillis = now,
            status = PracticeCompletionStatus.SAVE_FAILED,
            saveFailure = PracticeSaveFailure.NETWORK
        )
    )

    val sampleMessages = listOf(
        TranscriptMessageUiState(
            id = "m1",
            text = "Hello! What can I get for you today?",
            isUser = false,
            sender = SenderType.AI
        ),
        TranscriptMessageUiState(
            id = "m2",
            text = "I would like an iced latte with less sugar, please.",
            isUser = true,
            sender = SenderType.USER
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun Preview08AHistoryPopulated() {
    SpeakMateTheme {
        HistoryScreen(
            state = HistoryUiState(
                presentation = HistoryPresentation.POPULATED,
                filters = HistoryPreviewFixtures.filters,
                groups = HistoryPreviewFixtures.groups,
                pendingSessions = HistoryPreviewFixtures.pending,
                hasRefreshError = true,
                hasPartialUnreadable = true
            ),
            onSelectFilter = {},
            onOpenSession = {},
            onStartPractice = {},
            onRetry = {},
            onReturnToPath = {},
            onRetrySave = {},
            onSaveUnassessed = {},
            onRequestDiscard = {},
            onConfirmDiscard = {},
            onCancelDiscard = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08AHistoryAccessDenied() {
    SpeakMateTheme {
        HistoryScreen(
            state = HistoryUiState(
                presentation = HistoryPresentation.ACCESS_DENIED,
                filters = HistoryPreviewFixtures.filters,
                selectedFilterId = AppConstant.HISTORY_FILTER_LESSONS,
                loadFailure = HistoryReadFailure.ACCESS_DENIED
            ),
            onSelectFilter = {},
            onOpenSession = {},
            onStartPractice = {},
            onRetry = {},
            onReturnToPath = {},
            onRetrySave = {},
            onSaveUnassessed = {},
            onRequestDiscard = {},
            onConfirmDiscard = {},
            onCancelDiscard = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08AHistoryAllUnreadable() {
    SpeakMateTheme {
        HistoryScreen(
            state = HistoryUiState(
                presentation = HistoryPresentation.ALL_UNREADABLE,
                filters = HistoryPreviewFixtures.filters
            ),
            onSelectFilter = {},
            onOpenSession = {},
            onStartPractice = {},
            onRetry = {},
            onReturnToPath = {},
            onRetrySave = {},
            onSaveUnassessed = {},
            onRequestDiscard = {},
            onConfirmDiscard = {},
            onCancelDiscard = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08ASessionDetailGraded() {
    SpeakMateTheme {
        SessionDetailScreen(
            state = SessionDetailUiState(
                presentation = SessionDetailPresentation.COMPLETED,
                title = "Điều chỉnh đơn gọi món",
                practiceType = PracticeType.TRAINING_UNIT,
                startedAtMillis = System.currentTimeMillis(),
                duration = "05:00",
                result = HistoryResultPresentation.PASSED,
                isAssessed = true,
                requiredActions = listOf(
                    SessionActionUiState("a1", "Gọi đồ uống và chọn kích cỡ", true),
                    SessionActionUiState("a2", "Yêu cầu điều chỉnh lượng đường", false)
                ),
                criteria = listOf(
                    AssessmentCriterionUiState("c1", true, AssessmentCriterionType.RANGE),
                    AssessmentCriterionUiState("c2", false, AssessmentCriterionType.FLUENCY)
                ),
                messages = HistoryPreviewFixtures.sampleMessages
            ),
            onBack = {},
            onRetrySession = {},
            onRetryTranscript = {},
            onReturnToHistory = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08ASessionDetailPendingUnavailable() {
    SpeakMateTheme {
        SessionDetailScreen(
            state = SessionDetailUiState(
                presentation = SessionDetailPresentation.PENDING_UNAVAILABLE,
                loadFailure = HistoryReadFailure.NOT_FOUND
            ),
            onBack = {},
            onRetrySession = {},
            onRetryTranscript = {},
            onReturnToHistory = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08ADiscardDialog() {
    SpeakMateTheme {
        HistoryPendingDiscardDialog(onConfirm = {}, onDismiss = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08BHistoryListAwaitingConfirmation() {
    SpeakMateTheme {
        HistoryScreen(
            state = HistoryUiState(
                presentation = HistoryPresentation.POPULATED,
                filters = HistoryPreviewFixtures.filters,
                pendingSessions = listOf(
                    HistoryPendingSessionUiState(
                        id = "p-confirm",
                        title = "Điều chỉnh đơn gọi món",
                        practiceType = PracticeType.TRAINING_UNIT,
                        startedAtMillis = System.currentTimeMillis(),
                        status = PracticeCompletionStatus.SAVE_FAILED,
                        saveFailure = PracticeSaveFailure.NETWORK
                    )
                ),
                groups = HistoryPreviewFixtures.groups
            ),
            onSelectFilter = {},
            onOpenSession = {},
            onStartPractice = {},
            onRetry = {},
            onReturnToPath = {},
            onRetrySave = {},
            onSaveUnassessed = {},
            onRequestDiscard = {},
            onConfirmDiscard = {},
            onCancelDiscard = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08BSessionDetailAwaitingConfirmation() {
    SpeakMateTheme {
        SessionDetailScreen(
            state = SessionDetailUiState(
                presentation = SessionDetailPresentation.COMPLETED,
                title = "Điều chỉnh đơn gọi món",
                practiceType = PracticeType.TRAINING_UNIT,
                startedAtMillis = System.currentTimeMillis(),
                duration = "05:00",
                result = HistoryResultPresentation.PASSED,
                isAssessed = true,
                isTemporary = true,
                pendingStatus = PracticeCompletionStatus.SAVE_FAILED,
                saveFailure = PracticeSaveFailure.NETWORK,
                requiredActions = listOf(SessionActionUiState("a1", "Gọi đồ uống và chọn kích cỡ", true)),
                criteria = listOf(AssessmentCriterionUiState("c1", true, AssessmentCriterionType.RANGE)),
                messages = HistoryPreviewFixtures.sampleMessages
            ),
            onBack = {},
            onRetrySession = {},
            onRetryTranscript = {},
            onReturnToHistory = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08BSessionDetailCheckingSameAttempt() {
    SpeakMateTheme {
        SessionDetailScreen(
            state = SessionDetailUiState(
                presentation = SessionDetailPresentation.COMPLETED,
                title = "Điều chỉnh đơn gọi món",
                practiceType = PracticeType.TRAINING_UNIT,
                startedAtMillis = System.currentTimeMillis(),
                duration = "05:00",
                result = HistoryResultPresentation.PASSED,
                isAssessed = true,
                isTemporary = true,
                isCheckingSameAttempt = true,
                pendingStatus = PracticeCompletionStatus.SAVING,
                messages = HistoryPreviewFixtures.sampleMessages
            ),
            onBack = {},
            onRetrySession = {},
            onRetryTranscript = {},
            onReturnToHistory = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08BSessionDetailSaveConfirmed() {
    SpeakMateTheme {
        SessionDetailScreen(
            state = SessionDetailUiState(
                presentation = SessionDetailPresentation.COMPLETED,
                title = "Điều chỉnh đơn gọi món",
                practiceType = PracticeType.TRAINING_UNIT,
                startedAtMillis = System.currentTimeMillis(),
                duration = "05:00",
                result = HistoryResultPresentation.PASSED,
                isAssessed = true,
                isSaved = true,
                isSaveConfirmed = true,
                messages = HistoryPreviewFixtures.sampleMessages
            ),
            onBack = {},
            onRetrySession = {},
            onRetryTranscript = {},
            onReturnToHistory = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08BSessionDetailWritePermissionDenied() {
    SpeakMateTheme {
        SessionDetailScreen(
            state = SessionDetailUiState(
                presentation = SessionDetailPresentation.COMPLETED,
                title = "Điều chỉnh đơn gọi món",
                practiceType = PracticeType.TRAINING_UNIT,
                startedAtMillis = System.currentTimeMillis(),
                duration = "05:00",
                result = HistoryResultPresentation.PASSED,
                isAssessed = true,
                isTemporary = true,
                pendingStatus = PracticeCompletionStatus.SAVE_FAILED,
                saveFailure = PracticeSaveFailure.ACCESS_DENIED,
                messages = HistoryPreviewFixtures.sampleMessages
            ),
            onBack = {},
            onRetrySession = {},
            onRetryTranscript = {},
            onReturnToHistory = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08CGoalTempSaving() {
    SpeakMateTheme {
        SessionDetailScreen(
            state = SessionDetailUiState(
                presentation = SessionDetailPresentation.COMPLETED,
                title = "Đặt phòng khách sạn",
                practiceType = PracticeType.GOAL_ASSESSMENT,
                startedAtMillis = System.currentTimeMillis(),
                duration = "06:15",
                result = HistoryResultPresentation.PASSED,
                isAssessed = true,
                isTemporary = true,
                pendingStatus = PracticeCompletionStatus.SAVING,
                requiredActions = listOf(SessionActionUiState("a1", "Hỏi giá phòng và đặt cọc", true)),
                criteria = listOf(AssessmentCriterionUiState("c1", true, AssessmentCriterionType.INTERACTION)),
                messages = HistoryPreviewFixtures.sampleMessages
            ),
            onBack = {},
            onRetrySession = {},
            onRetryTranscript = {},
            onReturnToHistory = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08CFreePracticeTempSaveFailed() {
    SpeakMateTheme {
        SessionDetailScreen(
            state = SessionDetailUiState(
                presentation = SessionDetailPresentation.COMPLETED,
                title = "Văn phòng",
                practiceType = PracticeType.FREE_PRACTICE,
                startedAtMillis = System.currentTimeMillis(),
                duration = "04:32",
                result = HistoryResultPresentation.COMPLETED,
                isAssessed = false,
                isTemporary = true,
                pendingStatus = PracticeCompletionStatus.SAVE_FAILED,
                saveFailure = PracticeSaveFailure.NETWORK,
                messages = HistoryPreviewFixtures.sampleMessages
            ),
            onBack = {},
            onRetrySession = {},
            onRetryTranscript = {},
            onReturnToHistory = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Preview08CDiscardNamedDialog() {
    SpeakMateTheme {
        HistoryPendingDiscardDialog(
            onConfirm = {},
            onDismiss = {},
            sessionName = "Đặt phòng khách sạn"
        )
    }
}

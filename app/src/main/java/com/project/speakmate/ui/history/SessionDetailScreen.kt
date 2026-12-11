package com.project.speakmate.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.HistoryReadFailure
import com.project.speakmate.domain.model.PracticeCompletionStatus
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.domain.model.PracticeType
import com.project.speakmate.ui.components.assessment.AssessmentCriterionUiState
import com.project.speakmate.ui.components.assessment.assessmentCriterionTitle
import com.project.speakmate.ui.components.assessment.practiceSaveFailureText
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiState
import com.project.speakmate.ui.history.components.HistoryPendingDiscardDialog
import com.project.speakmate.ui.history.components.SessionRequiredActions
import com.project.speakmate.ui.history.components.SessionTranscriptMessage
import com.project.speakmate.ui.history.state.HistoryResultPresentation
import com.project.speakmate.ui.history.state.SessionDetailPresentation
import com.project.speakmate.ui.history.state.SessionDetailUiState
import com.project.speakmate.ui.theme.DesignColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    state: SessionDetailUiState,
    onBack: () -> Unit,
    onRetrySession: () -> Unit,
    onRetryTranscript: () -> Unit,
    onReturnToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onReturnToPath: () -> Unit = onReturnToHistory,
    listState: LazyListState = rememberLazyListState(),
    onRetryGrading: () -> Unit = {},
    onSaveUnassessed: () -> Unit = {},
    onRetrySave: () -> Unit = {},
    onRequestDiscard: () -> Unit = {},
    onConfirmDiscard: () -> Unit = {},
    onCancelDiscard: () -> Unit = {}
) {
    if (state.presentation == SessionDetailPresentation.PENDING_UNAVAILABLE) {
        PendingSessionUnavailableView(
            onBackToHistory = onReturnToHistory,
            onBackToPath = onReturnToPath,
            modifier = modifier
        )
        return
    }

    val typeLabel = state.practiceType?.let { rememberHistoryPracticeTypeLabel(it) }.orEmpty()
    val dateTime = rememberHistoryDateTime(state.startedAtMillis)
    val resultLabel = state.result?.takeUnless { it == HistoryResultPresentation.COMPLETED }?.let { historyResultText(it) }.orEmpty()
    val baseEyebrow =
        listOf(typeLabel, dateTime, state.duration, resultLabel)
            .filter(String::isNotBlank)
            .joinToString(" · ")
            .uppercase()
    val eyebrow =
        if (state.isSaveConfirmed) {
            if (baseEyebrow.isNotBlank()) stringResource(R.string.session_detail_save_confirmed_prefix, baseEyebrow)
            else stringResource(R.string.session_detail_save_confirmed_label)
        } else {
            baseEyebrow
        }

    val showPathFooter =
        state.practiceType == PracticeType.GOAL_ASSESSMENT &&
            (state.presentation == SessionDetailPresentation.COMPLETED ||
                state.presentation == SessionDetailPresentation.TRANSCRIPT_ERROR)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.session_detail_header),
                        style = MaterialTheme.typography.titleLarge,
                        color = DesignColor.Text
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.accessibility_back),
                            tint = DesignColor.Text
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DesignColor.Background
                )
            )
        },
        bottomBar = {
            if (showPathFooter) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    TextButton(
                        onClick = onReturnToPath,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = DesignColor.Primary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.goal_assessment_return_to_path),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.presentation) {
                SessionDetailPresentation.LOADING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = DesignColor.Primary
                        )
                        Text(
                            text =
                                stringResource(
                                    if (state.pendingStatus == PracticeCompletionStatus.GRADING)
                                        R.string.history_pending_grading
                                    else R.string.session_detail_loading_title
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted
                        )
                    }
                }

                SessionDetailPresentation.LOAD_ERROR -> {
                    val isBlocked =
                        state.loadFailure == HistoryReadFailure.NOT_FOUND ||
                            state.loadFailure == HistoryReadFailure.ACCESS_DENIED
                    DetailErrorView(
                        title =
                            stringResource(
                                if (isBlocked) R.string.session_detail_error_title
                                else R.string.session_detail_network_error_title
                            ),
                        body =
                            stringResource(
                                when (state.loadFailure) {
                                    HistoryReadFailure.NOT_FOUND -> R.string.session_detail_not_found
                                    HistoryReadFailure.ACCESS_DENIED -> R.string.session_detail_access_denied
                                    else -> R.string.session_detail_error_description
                                }
                            ),
                        ctaLabel =
                            stringResource(
                                if (isBlocked) R.string.session_detail_return_history else R.string.history_retry_load
                            ),
                        onCtaClick = if (isBlocked) onReturnToHistory else onRetrySession
                    )
                }

                SessionDetailPresentation.COMPLETED,
                SessionDetailPresentation.TRANSCRIPT_ERROR -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.pendingStatus == PracticeCompletionStatus.SAVING && !state.isSaved) {
                            if (state.isCheckingSameAttempt) {
                                item(key = "checking-same-attempt") {
                                    ConfirmationStatusCard(
                                        statusLabel = stringResource(R.string.session_detail_checking_same_attempt_title),
                                        body = stringResource(R.string.session_detail_checking_same_attempt_body)
                                    )
                                }
                            } else {
                                item(key = "saving-status") {
                                    TempStatusBannerCard(
                                        showSpinner = true,
                                        title = stringResource(R.string.session_detail_awaiting_confirmation_title),
                                        body = stringResource(R.string.session_detail_temp_viewing_body)
                                    )
                                }
                            }
                        }

                        if (state.hasSavedRefreshError) {
                            item(key = "saved-refresh-error") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = stringResource(R.string.session_detail_saved_refresh_error),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DesignColor.Error
                                    )
                                    FilledTonalButton(
                                        onClick = onRetrySession,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = DesignColor.SecondaryContainer,
                                            contentColor = DesignColor.OnSecondaryContainer
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.content_reload),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "session-header", contentType = SessionDetailUiState::class) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (state.isTemporary && !state.isSaveConfirmed) {
                                    Text(
                                        text =
                                            stringResource(
                                                when {
                                                    state.isSaved -> R.string.session_detail_saved_temporary
                                                    else -> R.string.practice_summary_pending_status
                                                }
                                            ),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DesignColor.Primary
                                    )
                                }
                                if (eyebrow.isNotBlank()) {
                                    Text(
                                        text = eyebrow,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DesignColor.Muted
                                    )
                                }
                                Text(
                                    text =
                                        state.title.ifBlank {
                                            if (state.pendingStatus == PracticeCompletionStatus.AWAITING_GRADING) {
                                                stringResource(R.string.history_recovery_title)
                                            } else {
                                                stringResource(R.string.history_content_unavailable)
                                            }
                                        },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = DesignColor.Text
                                )
                            }
                        }

                        if (state.isSaveConfirmed) {
                            item(key = "save-confirmed-banner") {
                                TempStatusBannerCard(
                                    showSpinner = false,
                                    title = stringResource(R.string.practice_summary_saved_status),
                                    body = stringResource(R.string.session_detail_temp_saved_body)
                                )
                            }
                        }

                        if (state.pendingStatus == PracticeCompletionStatus.SAVE_FAILED) {
                            if (state.canRetrySave) {
                                item(key = "save-retry-action") {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TempStatusBannerCard(
                                            showSpinner = false,
                                            title = stringResource(R.string.session_detail_temp_save_failed_title),
                                            body = stringResource(R.string.session_detail_temp_save_failed_body)
                                        )
                                        FilledTonalButton(
                                            onClick = onRetrySave,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = CircleShape,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = DesignColor.SecondaryContainer,
                                                contentColor = DesignColor.OnSecondaryContainer
                                            )
                                        ) {
                                            Text(
                                                text = stringResource(R.string.unit_result_retry_save),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            } else {
                                item(key = "save-blocked-card") {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = DesignColor.Surface,
                                            border = BorderStroke(1.dp, DesignColor.Border)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text =
                                                        stringResource(
                                                            if (state.saveFailure == PracticeSaveFailure.ACCESS_DENIED)
                                                                R.string.session_detail_write_permission_denied_title
                                                            else R.string.completion_save_blocked_title
                                                        ),
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = DesignColor.Text
                                                )
                                                Text(
                                                    text =
                                                        if (state.saveFailure == PracticeSaveFailure.ACCESS_DENIED)
                                                            stringResource(R.string.session_detail_write_permission_denied_body)
                                                        else practiceSaveFailureText(state.saveFailure),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = DesignColor.Muted
                                                )
                                            }
                                        }
                                        FilledTonalButton(
                                            onClick = onRequestDiscard,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = CircleShape,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = DesignColor.SecondaryContainer,
                                                contentColor = DesignColor.OnSecondaryContainer
                                            )
                                        ) {
                                            Text(
                                                text = stringResource(R.string.session_detail_discard_pending),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        when {
                            state.pendingStatus == PracticeCompletionStatus.AWAITING_GRADING -> {
                                item(key = "awaiting-grading") {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = stringResource(R.string.assessment_pending_title),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DesignColor.Text
                                        )
                                        Text(
                                            text = stringResource(R.string.assessment_pending_description),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DesignColor.Muted
                                        )
                                        Text(
                                            text = stringResource(R.string.session_detail_pending_content),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DesignColor.Text
                                        )
                                        FilledTonalButton(
                                            onClick = onRetryGrading,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = CircleShape,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = DesignColor.SecondaryContainer,
                                                contentColor = DesignColor.OnSecondaryContainer
                                            )
                                        ) {
                                            Text(
                                                text = stringResource(R.string.assessment_retry_grading),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = onSaveUnassessed,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = CircleShape,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = DesignColor.SecondaryContainer,
                                                contentColor = DesignColor.OnSecondaryContainer
                                            )
                                        ) {
                                            Text(
                                                text = stringResource(R.string.assessment_save_unassessed),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }

                            state.practiceType == PracticeType.FREE_PRACTICE -> {
                                item(key = "free-practice-ungraded") {
                                    Text(
                                        text = stringResource(R.string.session_detail_free_practice_ungraded),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DesignColor.Text
                                    )
                                }
                            }

                            !state.isAssessed -> {
                                item(key = "not-evaluated") {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = stringResource(R.string.session_detail_not_evaluated_title),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DesignColor.Text
                                        )
                                        Text(
                                            text =
                                                state.feedbackSummary?.takeIf(String::isNotBlank)
                                                    ?: stringResource(R.string.unit_result_insufficient_explanation),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DesignColor.Muted
                                        )
                                    }
                                }
                            }

                            else -> {
                                state.feedbackSummary?.takeIf(String::isNotBlank)?.let { feedback ->
                                    item(key = "feedback-summary") {
                                        Text(
                                            text = feedback,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DesignColor.Text
                                        )
                                    }
                                }
                            }
                        }

                        if (state.requiredActions.isNotEmpty()) {
                            item(key = "required-actions") {
                                SessionRequiredActions(state.requiredActions)
                            }
                        }

                        if (state.criteria.isNotEmpty()) {
                            val passedCount = state.criteria.count { it.isPassed }
                            item(key = "criteria-heading") {
                                Text(
                                    text =
                                        stringResource(
                                            R.string.session_detail_criteria_count_heading,
                                            passedCount,
                                            state.criteria.size
                                        ),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = DesignColor.Text,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(state.criteria, key = { "criterion:${it.id}" }) { criterion ->
                                DetailCriterionRow(criterion = criterion)
                            }
                        }

                        if (state.pendingStatus != PracticeCompletionStatus.AWAITING_GRADING) {
                            item(key = "transcript-heading", contentType = String::class) {
                                Column(
                                    modifier = Modifier.padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.session_detail_transcript_heading),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DesignColor.Text
                                    )
                                    if (state.isTranscriptTemporary) {
                                        Text(
                                            text = stringResource(R.string.session_detail_temporary_transcript),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DesignColor.Primary
                                        )
                                    }
                                }
                            }

                            if (state.isTranscriptLoading) {
                                item(key = "transcript-loading", contentType = SessionDetailPresentation.LOADING) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = DesignColor.Primary
                                        )
                                        Text(
                                            text = stringResource(R.string.session_detail_transcript_loading),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DesignColor.Muted
                                        )
                                    }
                                }
                            }

                            items(
                                items = state.messages,
                                key = { "message:${it.id}" },
                                contentType = { TranscriptMessageUiState::class }
                            ) { message ->
                                SessionTranscriptMessage(message)
                            }

                            if (state.presentation == SessionDetailPresentation.TRANSCRIPT_ERROR &&
                                !state.isTranscriptLoading
                            ) {
                                item(
                                    key = "transcript-error",
                                    contentType = SessionDetailPresentation.TRANSCRIPT_ERROR
                                ) {
                                    val isBlocked = state.transcriptFailure == HistoryReadFailure.ACCESS_DENIED
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = DesignColor.SurfaceContainer
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text =
                                                        stringResource(
                                                            if (isBlocked) R.string.session_detail_transcript_denied_title
                                                            else R.string.session_detail_transcript_error_title
                                                        ),
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = DesignColor.Text
                                                )
                                                Text(
                                                    text =
                                                        stringResource(
                                                            if (isBlocked) R.string.session_detail_transcript_denied_description
                                                            else R.string.session_detail_transcript_error_description
                                                        ),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = DesignColor.Muted
                                                )
                                            }
                                        }
                                        FilledTonalButton(
                                            onClick = if (isBlocked) onReturnToHistory else onRetryTranscript,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = CircleShape,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = DesignColor.SecondaryContainer,
                                                contentColor = DesignColor.OnSecondaryContainer
                                            )
                                        ) {
                                            Text(
                                                text =
                                                    stringResource(
                                                        if (isBlocked) R.string.session_detail_return_history
                                                        else R.string.session_detail_retry_transcript
                                                    ),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            } else if (!state.hasPendingContent) {
                                item(
                                    key = "pending-content",
                                    contentType = PracticeCompletionStatus.AWAITING_GRADING
                                ) {
                                    Text(
                                        text = stringResource(R.string.session_detail_pending_content),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DesignColor.Muted
                                    )
                                }
                            } else if (!state.isTranscriptLoading && state.messages.isEmpty()) {
                                item(key = "transcript-empty", contentType = TranscriptMessageUiState::class) {
                                    Text(
                                        text = stringResource(R.string.session_detail_transcript_empty),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DesignColor.Text
                                    )
                                }
                            }
                        }
                    }
                }

                SessionDetailPresentation.PENDING_UNAVAILABLE -> Unit
            }
        }

        if (state.isDiscardConfirmationVisible) {
            HistoryPendingDiscardDialog(
                onConfirm = onConfirmDiscard,
                onDismiss = onCancelDiscard,
                sessionName = state.title
            )
        }
    }
}

@Composable
private fun TempStatusBannerCard(
    showSpinner: Boolean,
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.SurfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSpinner) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = DesignColor.Primary
                    )
                }
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DesignColor.Text
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = DesignColor.Muted
            )
        }
    }
}

@Composable
private fun ConfirmationStatusCard(
    statusLabel: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.PrimaryContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = DesignColor.OnPrimaryContainer
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = DesignColor.OnPrimaryContainer
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = DesignColor.OnPrimaryContainer
            )
        }
    }
}

@Composable
private fun DetailCriterionRow(criterion: AssessmentCriterionUiState) {
    val title = assessmentCriterionTitle(criterion.criterion)
    val (chipLabel, chipBg, chipFg) =
        if (criterion.isPassed) {
            Triple(
                stringResource(R.string.placement_passed),
                DesignColor.SuccessContainer,
                DesignColor.OnSuccessContainer
            )
        } else {
            Triple(
                stringResource(R.string.placement_not_passed),
                DesignColor.ErrorSurface,
                DesignColor.OnErrorContainer
            )
        }
    val description =
        stringResource(
            if (criterion.isPassed) R.string.placement_criterion_met_feedback
            else R.string.placement_criterion_unmet_feedback
        )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = DesignColor.Text
                )
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = DesignColor.Muted
                )
            }
            Surface(shape = CircleShape, color = chipBg) {
                Text(
                    text = chipLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = chipFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DetailErrorView(
    title: String,
    body: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        AnimatedMascot(
            animation = MascotAnimation.NETWORK_ERROR,
            modifier = Modifier.size(160.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = DesignColor.Text,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = DesignColor.Muted,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onCtaClick,
            modifier = Modifier.height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = DesignColor.Primary,
                contentColor = DesignColor.OnPrimary
            ),
            contentPadding = PaddingValues(horizontal = 24.dp)
        ) {
            Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PendingSessionUnavailableView(
    onBackToHistory: () -> Unit,
    onBackToPath: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier.fillMaxSize(), color = DesignColor.Background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.history_pending_unavailable_header),
                style = MaterialTheme.typography.titleLarge,
                color = DesignColor.Text,
                modifier = Modifier.fillMaxWidth()
            )
            AnimatedMascot(
                animation = MascotAnimation.EMPTY_STATE,
                modifier = Modifier.size(172.dp)
            )
            Text(
                text = stringResource(R.string.history_pending_unavailable_title),
                style = MaterialTheme.typography.headlineSmall,
                color = DesignColor.Text,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.history_pending_unavailable_description),
                style = MaterialTheme.typography.bodyLarge,
                color = DesignColor.Muted,
                textAlign = TextAlign.Center
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onBackToHistory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DesignColor.Primary,
                        contentColor = DesignColor.OnPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.session_detail_return_history),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                OutlinedButton(
                    onClick = onBackToPath,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, DesignColor.Outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DesignColor.Primary)
                ) {
                    Text(
                        text = stringResource(R.string.goal_assessment_return_to_path),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

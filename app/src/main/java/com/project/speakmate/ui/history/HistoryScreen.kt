package com.project.speakmate.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PracticeCompletionStatus
import com.project.speakmate.ui.components.ContentFilterUiState
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.history.components.HistoryPendingDiscardDialog
import com.project.speakmate.ui.history.components.HistoryPendingSessionCard
import com.project.speakmate.ui.history.components.HistorySessionCard
import com.project.speakmate.ui.history.state.HistoryGroupUiState
import com.project.speakmate.ui.history.state.HistoryPendingSessionUiState
import com.project.speakmate.ui.history.state.HistoryPresentation
import com.project.speakmate.ui.history.state.HistorySessionUiState
import com.project.speakmate.ui.history.state.HistoryUiState
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.utils.AppConstant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onSelectFilter: (String) -> Unit,
    onOpenSession: (String) -> Unit,
    onStartPractice: () -> Unit,
    onRetry: () -> Unit,
    onReturnToPath: () -> Unit,
    onRetrySave: (String) -> Unit,
    onSaveUnassessed: (String) -> Unit,
    onRequestDiscard: (String) -> Unit,
    onConfirmDiscard: () -> Unit,
    onCancelDiscard: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPendingSession: (String) -> Unit = onOpenSession,
    onClearFilter: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    val allLabel = stringResource(R.string.history_filter_all)
    val lessonsLabel = stringResource(R.string.history_filter_lessons)
    val goalsLabel = stringResource(R.string.history_filter_goal)
    val freeLabel = stringResource(R.string.history_filter_free)
    val filters =
        remember(state.filters, allLabel, lessonsLabel, goalsLabel, freeLabel) {
            state.filters.map { filter ->
                filter.copy(
                    label =
                        when (filter.id) {
                            AppConstant.HISTORY_FILTER_LESSONS -> lessonsLabel
                            AppConstant.HISTORY_FILTER_GOALS -> goalsLabel
                            AppConstant.HISTORY_FILTER_FREE_PRACTICE -> freeLabel
                            else -> allLabel
                        }
                )
            }
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.navigation_history),
                        style = MaterialTheme.typography.titleLarge,
                        color = DesignColor.Text
                    )
                },
                actions = {
                    IconButton(onClick = onRetry, enabled = !state.isRefreshing) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.history_refresh_action),
                            tint = DesignColor.Text
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DesignColor.Background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (filters.isNotEmpty()) {
                HistoryFilterChipsRow(
                    filters = filters,
                    selectedId = state.selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.presentation == HistoryPresentation.LOADING && state.pendingSessions.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(48.dp),
                                color = DesignColor.Primary
                            )
                            Text(
                                text = stringResource(R.string.history_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = DesignColor.Muted
                            )
                        }
                    }

                    state.presentation == HistoryPresentation.EMPTY && state.pendingSessions.isEmpty() -> {
                        HistoryCenterState(
                            animation = MascotAnimation.EMPTY_STATE,
                            title = stringResource(R.string.history_empty_title),
                            body = stringResource(R.string.history_empty_description),
                            primaryLabel = stringResource(R.string.history_start_practice),
                            onPrimaryClick = onStartPractice
                        )
                    }

                    state.presentation == HistoryPresentation.NO_MATCH && state.pendingSessions.isEmpty() -> {
                        HistoryCenterState(
                            animation = MascotAnimation.EMPTY_STATE,
                            title = stringResource(R.string.history_no_match_title),
                            body = stringResource(R.string.history_no_match_description),
                            primaryLabel = stringResource(R.string.history_clear_filter),
                            onPrimaryClick = onClearFilter
                        )
                    }

                    state.presentation == HistoryPresentation.LOAD_ERROR && state.pendingSessions.isEmpty() -> {
                        HistoryCenterState(
                            animation = MascotAnimation.NETWORK_ERROR,
                            title = stringResource(R.string.history_error_title),
                            body = stringResource(R.string.history_error_description),
                            primaryLabel = stringResource(R.string.history_retry_load),
                            onPrimaryClick = onRetry,
                            secondaryLabel = stringResource(R.string.goal_assessment_return_to_path),
                            onSecondaryClick = onReturnToPath
                        )
                    }

                    state.presentation == HistoryPresentation.ACCESS_DENIED && state.pendingSessions.isEmpty() -> {
                        HistoryCenterState(
                            animation = MascotAnimation.NETWORK_ERROR,
                            title = stringResource(R.string.history_access_denied_title),
                            body = stringResource(R.string.history_access_denied_description),
                            primaryLabel = stringResource(R.string.history_retry_load),
                            onPrimaryClick = onRetry,
                            secondaryLabel = stringResource(R.string.goal_assessment_return_to_path),
                            onSecondaryClick = onReturnToPath
                        )
                    }

                    state.presentation == HistoryPresentation.ALL_UNREADABLE && state.pendingSessions.isEmpty() -> {
                        HistoryCenterState(
                            animation = MascotAnimation.NETWORK_ERROR,
                            title = stringResource(R.string.history_all_unreadable_title),
                            body = stringResource(R.string.history_all_unreadable_description),
                            primaryLabel = stringResource(R.string.history_retry_load),
                            onPrimaryClick = onRetry,
                            secondaryLabel = stringResource(R.string.goal_assessment_return_to_path),
                            onSecondaryClick = onReturnToPath
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            state = listState,
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (state.isRefreshing) {
                                item(key = "history-refreshing", contentType = "history-refreshing") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = DesignColor.Primary
                                        )
                                        Text(
                                            text = stringResource(R.string.history_refreshing),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DesignColor.Muted
                                        )
                                    }
                                }
                            }

                            if (state.hasRefreshError) {
                                item(key = "history-stale", contentType = "history-stale") {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = DesignColor.SurfaceContainer
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.history_stale_title),
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = DesignColor.Text
                                                )
                                                Text(
                                                    text = stringResource(R.string.history_stale_description),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = DesignColor.Text
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = onRetry,
                                            enabled = !state.isRefreshing,
                                            modifier = Modifier.height(48.dp),
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = DesignColor.Primary,
                                                contentColor = DesignColor.OnPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 24.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.history_stale_retry),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }

                            if (state.pendingSessions.isNotEmpty()) {
                                val hasAwaitingConfirmation =
                                    state.pendingSessions.any {
                                        it.status == PracticeCompletionStatus.SAVING ||
                                            it.status == PracticeCompletionStatus.SAVE_FAILED
                                    }
                                item(key = "history-pending-heading", contentType = "history-pending-heading") {
                                    if (hasAwaitingConfirmation) {
                                        Text(
                                            text = stringResource(R.string.history_pending_awaiting_confirmation_heading),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DesignColor.Muted,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.history_pending_section_title),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = DesignColor.Text
                                        )
                                    }
                                }
                                items(
                                    items = state.pendingSessions,
                                    key = { "pending:${it.id}" },
                                    contentType = { HistoryPendingSessionUiState::class }
                                ) { session ->
                                    val onRetrySession = remember(session.id, onRetrySave) { { onRetrySave(session.id) } }
                                    val onSaveSession =
                                        remember(session.id, onSaveUnassessed) { { onSaveUnassessed(session.id) } }
                                    val onDiscard =
                                        remember(session.id, onRequestDiscard) { { onRequestDiscard(session.id) } }
                                    val onOpen =
                                        remember(session.id, onOpenPendingSession) { { onOpenPendingSession(session.id) } }
                                    HistoryPendingSessionCard(
                                        session = session,
                                        onRetrySave = onRetrySession,
                                        onSaveUnassessed = onSaveSession,
                                        onDiscard = onDiscard,
                                        onOpen = onOpen
                                    )
                                }
                            }

                            if (state.presentation == HistoryPresentation.POPULATED) {
                                state.groups.forEach { group ->
                                    item(key = "group:${group.id}", contentType = HistoryGroupUiState::class) {
                                        val date = rememberHistoryDateGroupLabel(group.startedAtMillis)
                                        val groupLabel =
                                            if (state.pendingSessions.isNotEmpty()) {
                                                stringResource(R.string.history_saved_group_format, date)
                                            } else {
                                                date
                                            }
                                        Text(
                                            text = groupLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DesignColor.Muted,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                    items(
                                        items = group.sessions,
                                        key = { "session:${it.id}" },
                                        contentType = { HistorySessionUiState::class }
                                    ) { session ->
                                        val onOpen =
                                            remember(session.id, onOpenSession) { { onOpenSession(session.id) } }
                                        HistorySessionCard(
                                            session = session,
                                            onOpenSession = onOpen
                                        )
                                    }
                                }
                            }

                            if (state.hasPartialUnreadable) {
                                item(key = "history-partial-unreadable", contentType = "history-partial-unreadable") {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = stringResource(R.string.history_partial_unreadable),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DesignColor.Muted
                                        )
                                        FilledTonalButton(
                                            onClick = onRetry,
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
                                                text = stringResource(R.string.history_retry_load),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }

                            if (state.isLoadingMore || state.hasLoadMoreError) {
                                item(key = "history-more-status", contentType = "history-more-status") {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (state.isLoadingMore) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = DesignColor.Primary
                                                )
                                                Text(
                                                    text = stringResource(R.string.history_loading_more),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = DesignColor.Muted
                                                )
                                            }
                                        }
                                        if (state.hasLoadMoreError) {
                                            Text(
                                                text = stringResource(R.string.history_load_more_error),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = DesignColor.Error
                                            )
                                            OutlinedButton(
                                                onClick = onLoadMore,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp),
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, DesignColor.Outline),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = DesignColor.Primary
                                                )
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.content_retry),
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.pendingDiscardId != null) {
            HistoryPendingDiscardDialog(
                onConfirm = onConfirmDiscard,
                onDismiss = onCancelDiscard,
                sessionName = state.pendingDiscardTitle.orEmpty()
            )
        }
    }
}

@Composable
private fun HistoryFilterChipsRow(
    filters: List<ContentFilterUiState>,
    selectedId: String,
    onSelectFilter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        filters.forEach { filter ->
            val isSelected = filter.id == selectedId
            FilterChip(
                selected = isSelected,
                onClick = { onSelectFilter(filter.id) },
                modifier = Modifier.height(32.dp),
                shape = RoundedCornerShape(8.dp),
                label = {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = DesignColor.SecondaryContainer,
                    selectedLabelColor = DesignColor.OnSecondaryContainer,
                    labelColor = DesignColor.Muted
                ),
                border = if (isSelected) {
                    null
                } else {
                    FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = DesignColor.Outline
                    )
                }
            )
        }
    }
}

@Composable
private fun HistoryCenterState(
    animation: MascotAnimation,
    title: String,
    body: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        AnimatedMascot(
            animation = animation,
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
            onClick = onPrimaryClick,
            modifier = Modifier.height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = DesignColor.Primary,
                contentColor = DesignColor.OnPrimary
            ),
            contentPadding = PaddingValues(horizontal = 24.dp)
        ) {
            Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
        }
        if (secondaryLabel != null && onSecondaryClick != null) {
            TextButton(
                onClick = onSecondaryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.textButtonColors(contentColor = DesignColor.Primary)
            ) {
                Text(secondaryLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private data class HistoryStatusUi(
    val titleRes: Int,
    val descriptionRes: Int,
    val actionTextRes: Int,
    val onAction: () -> Unit
)

package com.project.speakmate.ui.profile.savedvocab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.domain.model.SavedVocabularyIdentity
import com.project.speakmate.domain.model.VocabularyItem
import com.project.speakmate.domain.rules.SavedVocabularyRules
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.profile.savedvocab.components.VocabularyCard
import com.project.speakmate.ui.profile.savedvocab.state.SavedVocabUiState
import com.project.speakmate.ui.theme.DesignColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedVocabScreen(
    uiState: SavedVocabUiState,
    onNavigateBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onPlayClick: (VocabularyItem) -> Unit,
    onDeleteClick: (VocabularyItem) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    onRetryDelete: () -> Unit = {},
    onDismissDeleteError: () -> Unit = {},
    onStartPractice: () -> Unit = {},
    onStopClick: () -> Unit = {},
    onRetryDeleteItem: (SavedVocabularyIdentity) -> Unit = { onRetryDelete() },
    onDismissDeleteErrorItem: (SavedVocabularyIdentity) -> Unit = { onDismissDeleteError() }
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var isSearchFocused by remember { mutableStateOf(false) }

    BackHandler(enabled = isImeVisible || isSearchFocused) {
        keyboard?.hide()
        focus.clearFocus()
    }

    val items = uiState.filteredVocabularies
    val trimmedQuery = uiState.searchQuery.trim()
    val isSearching = trimmedQuery.isNotEmpty()
    val isInitialLoading = uiState.isLoading && !uiState.hasLoaded
    val isInitialError = uiState.hasLoadError && !uiState.hasLoaded
    val isAllUnreadable = uiState.isAllRecordsUnreadable
    val isGlobalEmpty =
        !uiState.isLoading &&
            !uiState.hasLoadError &&
            uiState.allVocabularies.isEmpty() &&
            !isSearching &&
            uiState.deletingCount == 0 &&
            !isAllUnreadable

    Scaffold(
        modifier = modifier.fillMaxSize().imePadding(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.saved_vocab_title),
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DesignColor.Text
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            keyboard?.hide()
                            focus.clearFocus()
                            onStopClick()
                            onNavigateBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.accessibility_back),
                            tint = DesignColor.Text
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DesignColor.Background
                )
            )
        }
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding)

        when {
            isInitialLoading -> VocabLoadingStateView(modifier = contentModifier)

            isInitialError ->
                VocabStateMessageView(
                    animation = MascotAnimation.NETWORK_ERROR,
                    fallbackRes = R.drawable.ic_load_error,
                    title = stringResource(R.string.saved_vocab_error_title),
                    body = stringResource(R.string.saved_vocab_error_description),
                    actionLabel = stringResource(R.string.content_reload),
                    onAction = onRetry,
                    modifier = contentModifier
                )

            isAllUnreadable ->
                VocabStateMessageView(
                    animation = MascotAnimation.NETWORK_ERROR,
                    fallbackRes = R.drawable.ic_load_error,
                    title = stringResource(R.string.saved_vocab_unreadable_title),
                    body = stringResource(R.string.saved_vocab_unreadable_description),
                    actionLabel = stringResource(R.string.content_reload),
                    onAction = onRetry,
                    modifier = contentModifier
                )

            isGlobalEmpty ->
                VocabStateMessageView(
                    animation = MascotAnimation.EMPTY_STATE,
                    fallbackRes = R.drawable.ic_practice_empty_catalog,
                    title = stringResource(R.string.saved_vocab_empty_title),
                    body = stringResource(R.string.saved_vocab_empty_description),
                    actionLabel = stringResource(R.string.history_start_practice),
                    onAction = onStartPractice,
                    modifier = contentModifier
                )

            else -> {
                val activeDeleteErrors = resolveDeleteErrors(uiState)
                Column(
                    modifier = contentModifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VocabularySearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onClearQuery = onClearSearch,
                        onFocusChange = { isSearchFocused = it },
                        onSearchImeAction = {
                            keyboard?.hide()
                            focus.clearFocus()
                        }
                    )

                    if (uiState.isLoading && uiState.hasLoaded) {
                        VocabInlineSpinnerRow(text = stringResource(R.string.saved_vocab_refreshing))
                    } else if (uiState.hasLoadError && uiState.hasLoaded) {
                        VocabStaleBanner(onRefresh = onRetry)
                    }

                    val showInitialNotFoundView =
                        isSearching &&
                            items.isEmpty() &&
                            !uiState.isDepletedByDeleteInCurrentSearch &&
                            uiState.deletingCount == 0 &&
                            activeDeleteErrors.isEmpty()

                    if (showInitialNotFoundView) {
                        VocabStateMessageView(
                            animation = MascotAnimation.EMPTY_STATE,
                            fallbackRes = R.drawable.ic_practice_empty_catalog,
                            title = stringResource(R.string.saved_vocab_not_found_title, trimmedQuery),
                            body = stringResource(R.string.saved_vocab_not_found_description),
                            actionLabel = stringResource(R.string.saved_vocab_clear_search_action),
                            onAction = onClearSearch,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val statusLabel =
                            resolveHeaderStatusLabel(
                                uiState = uiState,
                                deleteErrorCount = activeDeleteErrors.size,
                                isSearching = isSearching,
                                trimmedQuery = trimmedQuery,
                                filteredCount = items.size
                            )
                        val deletingText =
                            if (uiState.deletingCount > 0) {
                                if (uiState.deletingIdentities.size == 1) {
                                    stringResource(
                                        R.string.saved_vocab_deleting_single,
                                        uiState.deletingIdentities.first().word
                                    )
                                } else {
                                    pluralStringResource(
                                        R.plurals.saved_vocab_deleting_multiple,
                                        uiState.deletingCount,
                                        uiState.deletingCount
                                    )
                                }
                            } else {
                                null
                            }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (statusLabel != null) {
                                item(key = "header_status_label", contentType = "count") {
                                    Text(
                                        text = statusLabel,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = DesignColor.Muted
                                    )
                                }
                            }

                            if (deletingText != null) {
                                item(key = "deleting_status", contentType = "deleting-status") {
                                    VocabInlineSpinnerRow(text = deletingText)
                                }
                            }

                            items(
                                items = activeDeleteErrors,
                                key = { "del_err_${it.word.length}:${it.word}${it.partOfSpeech}" },
                                contentType = { "delete-error" }
                            ) { errorIdentity ->
                                VocabularyDeleteErrorBanner(
                                    identity = errorIdentity,
                                    inActiveSearch = isSearching,
                                    onRetry = { onRetryDeleteItem(errorIdentity) },
                                    onDismiss = { onDismissDeleteErrorItem(errorIdentity) }
                                )
                            }

                            if (isSearching &&
                                items.isEmpty() &&
                                uiState.isDepletedByDeleteInCurrentSearch &&
                                uiState.deletingCount == 0 &&
                                activeDeleteErrors.isEmpty()) {
                                item(key = "empty_after_delete", contentType = "empty-after-delete") {
                                    Text(
                                        text = stringResource(R.string.saved_vocab_no_matches_compact),
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        color = DesignColor.Muted
                                    )
                                }
                            }

                            items(
                                items = items,
                                key = {
                                    val id = SavedVocabularyRules.getIdentity(it)
                                    "${id.word.length}:${id.word}${id.partOfSpeech}"
                                },
                                contentType = { VocabularyItem::class }
                            ) { item ->
                                val itemIdentity = SavedVocabularyRules.getIdentity(item)
                                val playbackStatus =
                                    if (uiState.pronunciationIdentity == itemIdentity &&
                                        uiState.playback.text == item.word) {
                                        uiState.playback.status
                                    } else {
                                        PronunciationState.IDLE
                                    }
                                val isDeletingThis = itemIdentity in uiState.deletingIdentities

                                VocabularyCard(
                                    item = item,
                                    onPlayClick = onPlayClick,
                                    onDeleteClick = onDeleteClick,
                                    playbackStatus = playbackStatus,
                                    onStopClick = onStopClick,
                                    deleteEnabled = !isDeletingThis
                                )
                            }

                            if (uiState.hasPartialUnreadableRecords) {
                                item(key = "partial_unreadable_retry", contentType = "partial-retry") {
                                    FilledTonalButton(
                                        onClick = onRetry,
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = DesignColor.SecondaryContainer,
                                            contentColor = DesignColor.OnSecondaryContainer
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.content_reload),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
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

private fun resolveDeleteErrors(uiState: SavedVocabUiState): List<SavedVocabularyIdentity> =
    when {
        uiState.failedDeletions.isNotEmpty() -> uiState.failedDeletions
        uiState.hasDeleteError && uiState.failedDeletionIdentity != null -> listOf(uiState.failedDeletionIdentity)
        else -> emptyList()
    }

@Composable
private fun resolveHeaderStatusLabel(
    uiState: SavedVocabUiState,
    deleteErrorCount: Int,
    isSearching: Boolean,
    trimmedQuery: String,
    filteredCount: Int
): String? =
    when {
        isSearching ->
            if (filteredCount == 0 || uiState.deletingCount > 0 || deleteErrorCount > 0) {
                pluralStringResource(R.plurals.saved_vocab_results_count_short, filteredCount, filteredCount)
            } else {
                pluralStringResource(R.plurals.saved_vocab_matching_words, filteredCount, filteredCount, trimmedQuery)
            }
        deleteErrorCount >= 2 ->
            pluralStringResource(R.plurals.saved_vocab_delete_failed_count, deleteErrorCount, deleteErrorCount)
        deleteErrorCount == 1 || uiState.deletingCount > 0 -> null
        uiState.hasPartialUnreadableRecords -> stringResource(R.string.saved_vocab_partial_unreadable)
        !uiState.newlySavedWord.isNullOrBlank() ->
            pluralStringResource(
                R.plurals.saved_vocab_newly_saved,
                uiState.visibleCount,
                uiState.visibleCount,
                uiState.newlySavedWord
            )
        else -> pluralStringResource(R.plurals.saved_vocab_total_words, uiState.visibleCount, uiState.visibleCount)
    }

@Composable
private fun VocabLoadingStateView(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(48.dp),
            color = DesignColor.Primary,
            trackColor = DesignColor.SurfaceContainerHigh
        )
        Text(
            text = stringResource(R.string.saved_vocab_loading),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = DesignColor.Muted
        )
    }
}

@Composable
private fun VocabStateMessageView(
    animation: MascotAnimation,
    fallbackRes: Int,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedMascot(
                animation = animation,
                modifier = Modifier.size(160.dp),
                fallbackRes = fallbackRes
            )
            Text(
                text = title,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                color = DesignColor.Text,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = DesignColor.Muted,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAction,
                modifier = Modifier.height(48.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DesignColor.Primary,
                    contentColor = DesignColor.OnPrimary
                )
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun VocabInlineSpinnerRow(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = DesignColor.Primary
        )
        Text(
            text = text,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = DesignColor.Muted
        )
    }
}

@Composable
private fun VocabStaleBanner(onRefresh: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.saved_vocab_stale_title),
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                color = DesignColor.Text
            )
            Text(
                text = stringResource(R.string.saved_vocab_stale_description),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = DesignColor.Text
            )
        }
        Button(
            onClick = onRefresh,
            modifier = Modifier.height(48.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DesignColor.Primary,
                contentColor = DesignColor.OnPrimary
            )
        ) {
            Text(
                text = stringResource(R.string.saved_vocab_retry_update),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun VocabularyDeleteErrorBanner(
    identity: SavedVocabularyIdentity,
    inActiveSearch: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val title =
        if (identity.partOfSpeech.isNotBlank()) {
            stringResource(R.string.saved_vocab_delete_item_failed_title, identity.word, identity.partOfSpeech)
        } else {
            stringResource(R.string.saved_vocab_delete_item_failed_no_pos_title, identity.word)
        }
    val bodyText =
        stringResource(
            if (inActiveSearch) R.string.saved_vocab_delete_item_failed_search_description
            else R.string.saved_vocab_delete_item_failed_description
        )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DesignColor.ErrorSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Medium,
                color = DesignColor.OnErrorContainer
            )
            Text(
                text = bodyText,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = DesignColor.OnErrorContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DesignColor.Primary,
                        contentColor = DesignColor.OnPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.content_retry),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, DesignColor.Outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = DesignColor.Primary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.content_close),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun VocabularySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSearchImeAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = CircleShape,
        color = DesignColor.SurfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = DesignColor.Muted
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.saved_vocab_search_placeholder),
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        color = DesignColor.Muted
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        color = DesignColor.Text
                    ),
                    cursorBrush = SolidColor(DesignColor.Primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchImeAction() }),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { onFocusChange(it.isFocused) }
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = onClearQuery) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.saved_vocab_clear_search),
                        tint = DesignColor.Muted
                    )
                }
            }
        }
    }
}

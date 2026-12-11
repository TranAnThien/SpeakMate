package com.project.speakmate.ui.call.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.project.speakmate.ui.call.state.CallDictionaryUiState
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiState
import com.project.speakmate.ui.theme.DesignColor
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun CallTranscriptSheet(
    messages: List<TranscriptMessageUiState>,
    dictionary: CallDictionaryUiState?,
    listState: LazyListState,
    onClose: () -> Unit,
    onSelectWord: (String, Int, String) -> Unit,
    onCloseDictionary: () -> Unit,
    onPlayDictionaryWord: () -> Unit,
    onSaveDictionaryWord: () -> Unit,
    onRetryDictionary: () -> Unit,
    modifier: Modifier = Modifier,
    onStopPronunciation: () -> Unit = {},
    hasReachedTranscriptLimit: Boolean = false,
    hintWord: String? = null,
    onShowWordHint: (String) -> Unit = {}
) {
    val visibleMessages = remember(messages) { messages.distinctBy { it.id } }
    val latestMessages by rememberUpdatedState(visibleMessages)
    val isAtBottom by remember(listState) { derivedStateOf { !listState.canScrollForward } }
    var isFollowing by remember(listState) {
        mutableStateOf(listState.layoutInfo.visibleItemsInfo.isEmpty() || !listState.canScrollForward)
    }
    var hasUnread by remember(listState) { mutableStateOf(false) }
    val dismissDistance = with(LocalDensity.current) { 96.dp.toPx() }
    val latestOnClose by rememberUpdatedState(onClose)
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val settleDrag = remember(dismissDistance) {
        {
            if (dragOffset >= dismissDistance) {
                latestOnClose()
            } else {
                dragOffset = 0f
            }
        }
    }
    val dragState = rememberDraggableState { delta -> dragOffset = (dragOffset + delta).coerceAtLeast(0f) }
    val swipeConnection = remember(settleDrag, listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) isFollowing = false
                if (available.y >= 0f || dragOffset <= 0f) return Offset.Zero
                val consumed = maxOf(available.y, -dragOffset)
                dragOffset += consumed
                return Offset(0f, consumed)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                dragOffset += available.y
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffset <= 0f) return Velocity.Zero
                settleDrag()
                return available
            }
        }
    }
    Surface(
        modifier =
            modifier
                .fillMaxSize()
                .graphicsLayer { translationY = dragOffset }
                .nestedScroll(swipeConnection)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { settleDrag() }
                )
                .pointerInput(Unit) { detectTapGestures { } },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = DesignColor.SurfaceContainerLow
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val sheetMaxHeight = maxHeight
            val density = LocalDensity.current
            val scope = rememberCoroutineScope()
            val latestDictionary by rememberUpdatedState(dictionary)
            var sheetPosition by remember { mutableStateOf(Offset.Zero) }
            var anchor by remember { mutableStateOf<Rect?>(null) }
            var popupHeight by remember { mutableIntStateOf(0) }
            val hasDictionary = dictionary != null
            LaunchedEffect(isAtBottom, listState.isScrollInProgress, hasDictionary) {
                if (hasDictionary) {
                    isFollowing = false
                } else if (isAtBottom) {
                    hasUnread = false
                    if (!listState.isScrollInProgress) isFollowing = true
                }
            }
            LaunchedEffect(listState) {
                var isInitial = true
                snapshotFlow {
                    val last = latestMessages.lastOrNull()
                    Triple(last?.id, last?.text, last?.isPartial)
                }
                    .distinctUntilChanged()
                    .collect { (id, _, _) ->
                        val wasInitial = isInitial
                        isInitial = false
                        if (id == null) return@collect
                        if (isFollowing && latestDictionary == null) {
                            listState.scrollToItem(latestMessages.lastIndex)
                            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.let {
                                listState.scrollBy(it.size.toFloat())
                            }
                        } else if (!wasInitial) {
                            hasUnread = true
                        }
                    }
            }
            val goToLatest = remember(onCloseDictionary, listState) {
                {
                    onCloseDictionary()
                    isFollowing = true
                    hasUnread = false
                    scope.launch {
                        if (latestMessages.isNotEmpty()) {
                            listState.animateScrollToItem(latestMessages.lastIndex)
                            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.let {
                                listState.scrollBy(it.size.toFloat())
                            }
                        }
                    }
                    Unit
                }
            }
            val selectWord = remember(onSelectWord) {
                { id: String, start: Int, word: String, bounds: Rect ->
                    anchor = bounds
                    onSelectWord(id, start, word)
                }
            }
            val updateAnchor = remember {
                { id: String, start: Int, bounds: Rect ->
                    val selection = latestDictionary
                    if (selection != null && selection.messageId == id && selection.selectionStart == start) anchor = bounds
                }
            }
            CallTranscriptContent(
                messages = visibleMessages,
                dictionary = dictionary,
                listState = listState,
                hasNewMessages = hasUnread && dictionary == null,
                hasReachedTranscriptLimit = hasReachedTranscriptLimit,
                hintWord = hintWord,
                onClose = onClose,
                onSelectWord = selectWord,
                onSelectionBoundsChanged = updateAnchor,
                onShowWordHint = onShowWordHint,
                onGoToLatest = goToLatest,
                modifier = Modifier.fillMaxSize().onGloballyPositioned { sheetPosition = it.positionInWindow() }
            )
            if (dictionary != null) {
                val width = minOf(288.dp, (maxWidth - 32.dp).coerceAtLeast(0.dp))
                val widthPx = with(density) { width.roundToPx() }
                val availableHeight = with(density) { maxHeight.roundToPx() }
                val availableWidth = with(density) { maxWidth.roundToPx() }
                val gap = with(density) { 8.dp.roundToPx() }
                Box(Modifier.width(width).offset {
                    val bounds = anchor
                    val center = bounds?.center?.x?.minus(sheetPosition.x) ?: availableWidth / 2f
                    val below = bounds?.bottom?.minus(sheetPosition.y)?.roundToInt()?.plus(gap) ?: 0
                    val above = bounds?.top?.minus(sheetPosition.y)?.roundToInt()?.minus(popupHeight + gap) ?: 0
                    IntOffset((center - widthPx / 2f).roundToInt().coerceIn(0, (availableWidth - widthPx).coerceAtLeast(0)),
                        (if (below + popupHeight <= availableHeight) below else above).coerceIn(0, (availableHeight - popupHeight).coerceAtLeast(0)))
                }) {
                    CallDictionaryPopup(
                        state = dictionary,
                        onClose = onCloseDictionary,
                        onPlayPronunciation = onPlayDictionaryWord,
                        onSaveWord = onSaveDictionaryWord,
                        onRetry = onRetryDictionary,
                        modifier = Modifier.heightIn(max = sheetMaxHeight).onSizeChanged { popupHeight = it.height },
                        onStopPronunciation = onStopPronunciation,
                        hasNewMessages = hasUnread,
                        onJumpToLatest = goToLatest
                    )
                }
            }
        }
    }
}

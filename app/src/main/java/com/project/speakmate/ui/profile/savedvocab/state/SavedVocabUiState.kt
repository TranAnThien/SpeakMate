package com.project.speakmate.ui.profile.savedvocab.state

import com.project.speakmate.domain.model.PronunciationPlaybackState
import com.project.speakmate.domain.model.SavedVocabularyIdentity
import com.project.speakmate.domain.model.VocabularyItem

data class SavedVocabUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val allVocabularies: List<VocabularyItem> = emptyList(),
    val filteredVocabularies: List<VocabularyItem> = emptyList(),
    val hasLoadError: Boolean = false,
    val hasDeleteError: Boolean = false,
    val failedDeletionIdentity: SavedVocabularyIdentity? = null,
    val failedDeletions: List<SavedVocabularyIdentity> = emptyList(),
    val deletingIdentities: List<SavedVocabularyIdentity> = emptyList(),
    val hasLoaded: Boolean = false,
    val visibleCount: Int = 0,
    val deletingCount: Int = 0,
    val unreadableCount: Int = 0,
    val newlySavedWord: String? = null,
    val isDepletedByDeleteInCurrentSearch: Boolean = false,
    val playback: PronunciationPlaybackState = PronunciationPlaybackState(),
    val pronunciationIdentity: SavedVocabularyIdentity? = null
) {
    val isAllRecordsUnreadable: Boolean
        get() =
            hasLoaded &&
                !isLoading &&
                !hasLoadError &&
                visibleCount == 0 &&
                deletingCount == 0 &&
                unreadableCount > 0

    val hasPartialUnreadableRecords: Boolean
        get() = hasLoaded && visibleCount > 0 && unreadableCount > 0
}

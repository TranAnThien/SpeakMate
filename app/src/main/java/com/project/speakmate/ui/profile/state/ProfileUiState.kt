package com.project.speakmate.ui.profile.state

import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.components.assessment.AssessmentCriterionUiState

sealed interface SavedVocabularyCountState {
    data object Counting : SavedVocabularyCountState

    data class Counted(val count: Int) : SavedVocabularyCountState

    data object Unknown : SavedVocabularyCountState
}

data class ProfileUiState(
    val displayName: String = "",
    val email: String = "",
    val avatarUrl: String? = null,
    val skills: List<AssessmentCriterionUiState> = emptyList(),
    val isProfileLoadFailed: Boolean = false,
    val level: SpeakingLevel? = null,
    val isLoading: Boolean = true,
    val hasLoaded: Boolean = false,
    val lastAssessedAtMillis: Long? = null,
    val lastPromotedAtMillis: Long? = null,
    val savedVocabularyCount: Int? = null,
    val isSavedVocabularyCountFailed: Boolean = false
) {
    val isPromoted: Boolean
        get() =
            level != null &&
                level != SpeakingLevel.NOT_ASSESSED &&
                level != SpeakingLevel.A1 &&
                lastPromotedAtMillis != null

    val savedVocabularyCountState: SavedVocabularyCountState
        get() =
            when {
                isSavedVocabularyCountFailed -> SavedVocabularyCountState.Unknown
                savedVocabularyCount != null -> SavedVocabularyCountState.Counted(savedVocabularyCount)
                else -> SavedVocabularyCountState.Counting
            }
}

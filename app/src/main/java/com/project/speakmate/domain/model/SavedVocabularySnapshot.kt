package com.project.speakmate.domain.model

data class SavedVocabularySnapshot(
    val items: List<VocabularyItem>,
    val unreadableCount: Int = 0
)

package com.project.speakmate.domain.repository

import com.project.speakmate.domain.model.SavedVocabularyIdentity
import com.project.speakmate.domain.model.SavedVocabularySnapshot
import com.project.speakmate.domain.model.VocabularyItem
import com.project.speakmate.domain.model.VocabularySaveResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SavedVocabularyRepository {
    fun observeSavedVocabularies(): Flow<List<VocabularyItem>>

    fun observeSavedVocabularySnapshot(): Flow<SavedVocabularySnapshot> =
        observeSavedVocabularies().map { SavedVocabularySnapshot(items = it) }

    suspend fun saveVocabulary(item: VocabularyItem): Result<VocabularySaveResult>
    suspend fun removeVocabulary(word: String, partOfSpeech: String): Result<Unit>
    suspend fun removeVocabularies(userId: String, identities: List<SavedVocabularyIdentity>): Result<Unit>
}

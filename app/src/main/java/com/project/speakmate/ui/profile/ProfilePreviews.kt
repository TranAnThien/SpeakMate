package com.project.speakmate.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.project.speakmate.domain.model.AppLanguage
import com.project.speakmate.domain.model.LearningExample
import com.project.speakmate.domain.model.PronunciationPlaybackState
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.domain.model.SavedVocabularyIdentity
import com.project.speakmate.domain.model.SpeakingCriteriaResult
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.VocabularyItem
import com.project.speakmate.ui.components.assessment.AssessmentCriteriaUiMapper
import com.project.speakmate.ui.profile.savedvocab.SavedVocabScreen
import com.project.speakmate.ui.profile.savedvocab.state.SavedVocabUiState
import com.project.speakmate.ui.profile.state.ProfileUiState
import com.project.speakmate.ui.profile.state.SettingsDialog
import com.project.speakmate.ui.profile.state.SettingsUiState
import com.project.speakmate.ui.theme.SpeakMateTheme

private object ProfilePreviewFixtures {
    private val sampleCriteria =
        AssessmentCriteriaUiMapper.toCriteria(
            SpeakingCriteriaResult(
                rangeMet = true,
                accuracyMet = false,
                fluencyMet = true,
                interactionMet = true,
                coherenceMet = false
            )
        )

    val populated =
        ProfileUiState(
            displayName = "Đặng Trần Anh Quân",
            email = "quandang@example.com",
            level = SpeakingLevel.B1,
            isLoading = false,
            hasLoaded = true,
            lastAssessedAtMillis = 1_795_910_400_000L,
            lastPromotedAtMillis = 1_795_910_400_000L,
            savedVocabularyCount = 18,
            skills = sampleCriteria
        )
}

@Preview(showBackground = true)
@Composable
private fun ProfileLoadingPreview() {
    SpeakMateTheme {
        ProfileScreen(
            state = ProfileUiState(isLoading = true, hasLoaded = false),
            onOpenSettings = {},
            onOpenVocabulary = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileErrorPreview() {
    SpeakMateTheme {
        ProfileScreen(
            state = ProfileUiState(isLoading = false, hasLoaded = false, isProfileLoadFailed = true),
            onOpenSettings = {},
            onOpenVocabulary = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileStalePreview() {
    SpeakMateTheme {
        ProfileScreen(
            state = ProfilePreviewFixtures.populated.copy(isProfileLoadFailed = true),
            onOpenSettings = {},
            onOpenVocabulary = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileUpdatingPreview() {
    SpeakMateTheme {
        ProfileScreen(
            state = ProfilePreviewFixtures.populated.copy(isLoading = true),
            onOpenSettings = {},
            onOpenVocabulary = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileUnassessedPreview() {
    SpeakMateTheme {
        ProfileScreen(
            state =
                ProfileUiState(
                    displayName = "Đặng Trần Anh Quân",
                    email = "quandang@example.com",
                    level = SpeakingLevel.NOT_ASSESSED,
                    isLoading = false,
                    hasLoaded = true,
                    savedVocabularyCount = 0
                ),
            onOpenSettings = {},
            onOpenVocabulary = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileSavedWordsCountingAndUnknownPreview() {
    SpeakMateTheme {
        ProfileScreen(
            state =
                ProfilePreviewFixtures.populated.copy(
                    savedVocabularyCount = null,
                    isSavedVocabularyCountFailed = true,
                    skills = emptyList()
                ),
            onOpenSettings = {},
            onOpenVocabulary = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsIdlePreview() {
    SpeakMateTheme {
        SettingsScreen(
            state = SettingsUiState(),
            onBack = {},
            onSelectLanguage = {},
            onOpenPrivacyPolicy = {},
            onOpenTerms = {},
            onRequestSignOut = {},
            onConfirmSignOut = {},
            onCancelSignOut = {},
            languageLabel = "Tiếng Việt"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsPendingIncreasedDialogPreview() {
    SpeakMateTheme {
        SettingsScreen(
            state =
                SettingsUiState(
                    activeDialog = SettingsDialog.SignOutConfirmation,
                    pendingCompletionCount = 3,
                    previousPendingCompletionCount = 1
                ),
            onBack = {},
            onSelectLanguage = {},
            onOpenPrivacyPolicy = {},
            onOpenTerms = {},
            onRequestSignOut = {},
            onConfirmSignOut = {},
            onCancelSignOut = {},
            languageLabel = "Tiếng Việt"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LanguageSaveErrorPreview() {
    SpeakMateTheme {
        LanguageScreen(
            selectedLanguage = AppLanguage.VIETNAMESE,
            isLoading = false,
            isSaving = false,
            isSaveFailed = true,
            hasLoadError = false,
            onBack = {},
            onSelectLanguage = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsDefaultSignOutConfirmPreview() {
    SpeakMateTheme {
        SettingsScreen(
            state =
                SettingsUiState(
                    activeDialog = SettingsDialog.SignOutConfirmation,
                    pendingCompletionCount = 0
                ),
            onBack = {},
            onSelectLanguage = {},
            onOpenPrivacyPolicy = {},
            onOpenTerms = {},
            onRequestSignOut = {},
            onConfirmSignOut = {},
            onCancelSignOut = {},
            languageLabel = "Tiếng Việt"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVocabPopulatedPreview() {
    val sampleWords =
        listOf(
            VocabularyItem(
                word = "receipt",
                mean = "hóa đơn",
                phonetic = "/rɪˈsiːt/",
                partOfSpeech = "danh từ",
                example = LearningExample("Could I have the receipt, please?", "Cho tôi xin hóa đơn được không?")
            ),
            VocabularyItem(
                word = "reschedule",
                mean = "đổi lịch hẹn",
                phonetic = "/ˌriːˈʃedʒuːl/",
                partOfSpeech = "động từ",
                example = LearningExample("Let's reschedule our meeting.", "Hãy dời lịch cuộc họp nhé.")
            )
        )
    SpeakMateTheme {
        SavedVocabScreen(
            uiState =
                SavedVocabUiState(
                    isLoading = false,
                    hasLoaded = true,
                    allVocabularies = sampleWords,
                    filteredVocabularies = sampleWords,
                    visibleCount = sampleWords.size
                ),
            onNavigateBack = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onPlayClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVocabNotFoundPreview() {
    SpeakMateTheme {
        SavedVocabScreen(
            uiState =
                SavedVocabUiState(
                    isLoading = false,
                    hasLoaded = true,
                    searchQuery = "xyz",
                    allVocabularies =
                        listOf(
                            VocabularyItem(
                                word = "receipt",
                                mean = "hóa đơn",
                                phonetic = "/rɪˈsiːt/",
                                partOfSpeech = "danh từ",
                                example = LearningExample("", "")
                            )
                        ),
                    filteredVocabularies = emptyList(),
                    visibleCount = 1
                ),
            onNavigateBack = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onPlayClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVocab09CAudioPreparingAndErrorsPreview() {
    val sampleWords =
        listOf(
            VocabularyItem(
                word = "large",
                mean = "lớn",
                phonetic = "",
                partOfSpeech = "",
                example = LearningExample("", "")
            ),
            VocabularyItem(
                word = "receipt",
                mean = "hóa đơn",
                phonetic = "/rɪˈsiːt/",
                partOfSpeech = "danh từ",
                example = LearningExample("Could I have the receipt, please?", "")
            )
        )
    SpeakMateTheme {
        SavedVocabScreen(
            uiState =
                SavedVocabUiState(
                    isLoading = false,
                    hasLoaded = true,
                    hasLoadError = true,
                    allVocabularies = sampleWords,
                    filteredVocabularies = sampleWords,
                    visibleCount = sampleWords.size,
                    unreadableCount = 1,
                    failedDeletions = listOf(SavedVocabularyIdentity("receipt", "danh từ")),
                    hasDeleteError = true,
                    playback = PronunciationPlaybackState(text = "large", status = PronunciationState.LOADING),
                    pronunciationIdentity = SavedVocabularyIdentity("large", "")
                ),
            onNavigateBack = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onPlayClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVocab09CAllUnreadablePreview() {
    SpeakMateTheme {
        SavedVocabScreen(
            uiState =
                SavedVocabUiState(
                    isLoading = false,
                    hasLoaded = true,
                    unreadableCount = 4
                ),
            onNavigateBack = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onPlayClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVocab09DDepletedAfterDeletePreview() {
    SpeakMateTheme {
        SavedVocabScreen(
            uiState =
                SavedVocabUiState(
                    isLoading = false,
                    hasLoaded = true,
                    searchQuery = "re",
                    allVocabularies =
                        listOf(
                            VocabularyItem(
                                word = "order",
                                mean = "đặt món",
                                phonetic = "",
                                partOfSpeech = "động từ",
                                example = LearningExample("", "")
                            )
                        ),
                    filteredVocabularies = emptyList(),
                    visibleCount = 1,
                    isDepletedByDeleteInCurrentSearch = true
                ),
            onNavigateBack = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onPlayClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVocab09DDeleteErrorInSearchPreview() {
    val receipt =
        VocabularyItem(
            word = "receipt",
            mean = "hóa đơn",
            phonetic = "/rɪˈsiːt/",
            partOfSpeech = "danh từ",
            example = LearningExample("Could I have the receipt, please?", "")
        )
    SpeakMateTheme {
        SavedVocabScreen(
            uiState =
                SavedVocabUiState(
                    isLoading = false,
                    hasLoaded = true,
                    searchQuery = "re",
                    allVocabularies = listOf(receipt),
                    filteredVocabularies = listOf(receipt),
                    visibleCount = 1,
                    failedDeletions = listOf(SavedVocabularyIdentity("receipt", "danh từ")),
                    hasDeleteError = true
                ),
            onNavigateBack = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onPlayClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedVocab09EPlayingAndErrorPreview() {
    val receipt =
        VocabularyItem(
            word = "receipt",
            mean = "hóa đơn",
            phonetic = "/rɪˈsiːt/",
            partOfSpeech = "danh từ",
            example = LearningExample("Could I have the receipt, please?", "")
        )
    val upgrade =
        VocabularyItem(
            word = "upgrade",
            mean = "nâng cấp",
            phonetic = "/ʌpˈɡreɪd/",
            partOfSpeech = "động từ",
            example = LearningExample("We should upgrade the system.", "")
        )
    SpeakMateTheme {
        SavedVocabScreen(
            uiState =
                SavedVocabUiState(
                    isLoading = false,
                    hasLoaded = true,
                    allVocabularies = listOf(receipt, upgrade),
                    filteredVocabularies = listOf(receipt, upgrade),
                    visibleCount = 2,
                    playback = PronunciationPlaybackState(text = "receipt", status = PronunciationState.PLAYING),
                    pronunciationIdentity = SavedVocabularyIdentity("receipt", "danh từ")
                ),
            onNavigateBack = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onPlayClick = {},
            onDeleteClick = {}
        )
    }
}

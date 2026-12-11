package com.project.speakmate.ui.profile

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.project.speakmate.R
import com.project.speakmate.domain.model.SpeakingCriteriaResult
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.components.assessment.AssessmentCriteriaUiMapper
import com.project.speakmate.ui.profile.state.ProfileUiState
import com.project.speakmate.ui.theme.SpeakMateTheme
import com.project.speakmate.utils.extension.toDateLabel
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val targetContext = InstrumentationRegistry.getInstrumentation().targetContext

    private var settingsCount = 0
    private var vocabularyCount = 0
    private var startPlacementCount = 0
    private var retryCount = 0
    private var retryVocabCount = 0

    @Test
    fun unassessedStateShowsStartPlacementAction() {
        showScreen(
            ProfileUiState(
                displayName = "Đặng Trần Anh Quân",
                email = "quandang@example.com",
                level = SpeakingLevel.NOT_ASSESSED,
                isLoading = false,
                hasLoaded = true
            )
        )

        composeRule
            .onNodeWithText(targetContext.getString(R.string.profile_unassessed_title))
            .assertExists()
        composeRule.onNodeWithText(targetContext.getString(R.string.profile_unassessed_cta)).performClick()
        assertEquals(1, startPlacementCount)
    }

    @Test
    fun initialErrorStateShowsRetryAndSettingsActions() {
        showScreen(
            ProfileUiState(
                isLoading = false,
                hasLoaded = false,
                isProfileLoadFailed = true
            )
        )

        composeRule.onNodeWithText(targetContext.getString(R.string.profile_error_title)).assertExists()
        composeRule.onNodeWithText(targetContext.getString(R.string.content_retry)).performClick()
        composeRule.onNodeWithText(targetContext.getString(R.string.settings_header)).performClick()

        assertEquals(1, retryCount)
        assertEquals(1, settingsCount)
    }

    @Test
    fun unknownSavedVocabularyCountShowsRetryButtonAndInvokesCallback() {
        showScreen(
            ProfileUiState(
                displayName = "Đặng Trần Anh Quân",
                email = "quandang@example.com",
                level = SpeakingLevel.A2,
                isLoading = false,
                hasLoaded = true,
                savedVocabularyCount = null,
                isSavedVocabularyCountFailed = true
            )
        )

        composeRule
            .onNodeWithText(targetContext.getString(R.string.profile_saved_vocabulary_unknown))
            .assertExists()
        composeRule
            .onNodeWithText(targetContext.getString(R.string.profile_retry_count_words))
            .performClick()

        assertEquals(1, retryVocabCount)
    }

    @Test
    fun promotedA2ProfileDisplaysConfirmedLevelDateVocabularyCountAndCriteria() {
        assertPromotedProfileDisplaysLevel(SpeakingLevel.A2)
    }

    @Test
    fun promotedB1ProfileDisplaysConfirmedLevelDateVocabularyCountAndCriteria() {
        assertPromotedProfileDisplaysLevel(SpeakingLevel.B1)
    }

    @Test
    fun promotedB2ProfileDisplaysConfirmedLevelDateVocabularyCountAndCriteria() {
        assertPromotedProfileDisplaysLevel(SpeakingLevel.B2)
    }

    private fun assertPromotedProfileDisplaysLevel(level: SpeakingLevel) {
        val promotedMillis = 1_795_910_400_000L
        val expectedDate = Date(promotedMillis).toDateLabel()
        val criteria =
            SpeakingCriteriaResult(
                rangeMet = true,
                accuracyMet = false,
                fluencyMet = true,
                interactionMet = true,
                coherenceMet = true
            )

        showScreen(
            ProfileUiState(
                displayName = "Đặng Trần Anh Quân",
                email = "quandang@example.com",
                level = level,
                isLoading = false,
                hasLoaded = true,
                lastAssessedAtMillis = promotedMillis,
                lastPromotedAtMillis = promotedMillis,
                savedVocabularyCount = 12,
                skills = AssessmentCriteriaUiMapper.toCriteria(criteria)
            )
        )

        composeRule
            .onNodeWithText(targetContext.getString(R.string.profile_estimated_level, level.name))
            .assertExists()
        composeRule
            .onNodeWithText(targetContext.getString(R.string.profile_promoted_description, expectedDate))
            .assertExists()
        composeRule
            .onNodeWithText(targetContext.getString(R.string.profile_saved_vocabulary_count, 12))
            .assertExists()
        composeRule
            .onNodeWithText(targetContext.getString(R.string.profile_skills_heading))
            .assertExists()
        composeRule
            .onNodeWithText(targetContext.getString(R.string.unit_result_criterion_range_title))
            .assertExists()
    }

    @Test
    fun settingsAndVocabularyActionsInvokeCallbacks() {
        showScreen(
            ProfileUiState(
                displayName = "Đặng Trần Anh Quân",
                email = "quandang@example.com",
                level = SpeakingLevel.A2,
                isLoading = false,
                hasLoaded = true,
                savedVocabularyCount = 5
            )
        )

        composeRule.onNodeWithContentDescription(targetContext.getString(R.string.settings_header)).performClick()
        composeRule
            .onNodeWithText(targetContext.getString(R.string.profile_saved_vocabulary_count, 5))
            .performClick()

        assertEquals(1, settingsCount)
        assertEquals(1, vocabularyCount)
    }

    private fun showScreen(state: ProfileUiState) {
        composeRule.setContent {
            SpeakMateTheme {
                ProfileScreen(
                    state = state,
                    onOpenSettings = { settingsCount++ },
                    onOpenVocabulary = { vocabularyCount++ },
                    onRetryProfile = { retryCount++ },
                    onStartPlacement = { startPlacementCount++ },
                    onRetryVocabularyCount = { retryVocabCount++ }
                )
            }
        }
    }
}

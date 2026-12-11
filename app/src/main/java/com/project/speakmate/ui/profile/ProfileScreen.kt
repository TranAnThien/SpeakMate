package com.project.speakmate.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.components.assessment.AssessmentCriterionUiState
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.profile.components.ProfileHeader
import com.project.speakmate.ui.profile.components.ProfileIdentity
import com.project.speakmate.ui.profile.components.ProfileSkillCard
import com.project.speakmate.ui.profile.state.ProfileUiState
import com.project.speakmate.ui.profile.state.SavedVocabularyCountState
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.components.PathLevelBadge
import com.project.speakmate.utils.extension.toDateLabel
import java.util.Date

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onOpenSettings: () -> Unit,
    onOpenVocabulary: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onRetryProfile: () -> Unit = {},
    onStartPlacement: () -> Unit = {},
    onRetryVocabularyCount: () -> Unit = {}
) {
    val isInitialError = !state.hasLoaded && state.isProfileLoadFailed
    val isInitialLoading = !state.hasLoaded && state.isLoading

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ProfileHeader(
                onOpenSettings = onOpenSettings,
                showSettingsAction = !isInitialError
            )
        }
    ) { innerPadding ->
        when {
            isInitialLoading -> {
                ProfileLoadingContent(
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            isInitialError -> {
                ProfileErrorContent(
                    onRetry = onRetryProfile,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            else -> {
                ProfilePopulatedContent(
                    state = state,
                    listState = listState,
                    onRetryProfile = onRetryProfile,
                    onStartPlacement = onStartPlacement,
                    onOpenVocabulary = onOpenVocabulary,
                    onRetryVocabularyCount = onRetryVocabularyCount,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun ProfileLoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                color = DesignColor.Primary,
                trackColor = DesignColor.SurfaceContainerHigh
            )
            Text(
                text = stringResource(R.string.profile_loading_title),
                fontSize = 24.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                color = DesignColor.Text,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.profile_loading_description),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = DesignColor.Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ProfileErrorContent(
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedMascot(
                animation = MascotAnimation.NETWORK_ERROR,
                modifier = Modifier.size(160.dp)
            )
            Text(
                text = stringResource(R.string.profile_error_title),
                fontSize = 24.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                color = DesignColor.Text,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.profile_error_description),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = DesignColor.Muted,
                textAlign = TextAlign.Center
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.width(212.dp).height(48.dp),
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
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.width(212.dp).height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = DesignColor.Primary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.settings_header),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfilePopulatedContent(
    state: ProfileUiState,
    listState: LazyListState,
    onRetryProfile: () -> Unit,
    onStartPlacement: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onRetryVocabularyCount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val promotedDate =
        remember(state.lastPromotedAtMillis) {
            state.lastPromotedAtMillis?.let { Date(it).toDateLabel() }
        }
    val assessedDate =
        remember(state.lastAssessedAtMillis) {
            state.lastAssessedAtMillis?.let { Date(it).toDateLabel() }
        }
    val savedWordsState = state.savedVocabularyCountState

    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.isProfileLoadFailed) {
            item(key = "profile-stale", contentType = "profile-stale") {
                StaleProfileBanner(onRetry = onRetryProfile)
            }
        } else if (state.isLoading) {
            item(key = "profile-updating", contentType = "profile-updating") {
                UpdatingProfileRow()
            }
        }

        item(key = "profile-identity", contentType = "profile-identity") {
            ProfileIdentity(
                displayName = state.displayName,
                email = state.email,
                avatarUrl = state.avatarUrl
            )
        }

        item(key = "profile-level-card", contentType = "profile-level-card") {
            val level = state.level
            if (level == null || level == SpeakingLevel.NOT_ASSESSED) {
                UnassessedLevelCard(onStartAssessment = onStartPlacement)
            } else {
                EstimatedLevelTonalCard(
                    level = level.name,
                    isPromoted = state.isPromoted,
                    promotedDate = promotedDate,
                    assessedDate = assessedDate
                )
            }
        }

        item(key = "profile-saved-vocabulary", contentType = "profile-saved-vocabulary") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SavedWordsNavRow(
                    savedWordsState = savedWordsState,
                    onClick = onOpenVocabulary
                )
                if (savedWordsState is SavedVocabularyCountState.Unknown) {
                    FilledTonalButton(
                        onClick = onRetryVocabularyCount,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DesignColor.SecondaryContainer,
                            contentColor = DesignColor.OnSecondaryContainer
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.profile_retry_count_words),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (state.level != null && state.level != SpeakingLevel.NOT_ASSESSED && state.skills.isNotEmpty()) {
            item(key = "skills-heading", contentType = String::class) {
                Text(
                    text = stringResource(R.string.profile_skills_heading),
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DesignColor.Text
                )
            }
            itemsIndexed(
                items = state.skills,
                key = { _, skill -> "skill:${skill.id}" },
                contentType = { _, _ -> AssessmentCriterionUiState::class }
            ) { _, skill ->
                ProfileSkillCard(skill)
            }
        }
    }
}

@Composable
private fun StaleProfileBanner(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.profile_stale_description),
            fontSize = 16.sp,
            lineHeight = 24.sp,
            color = DesignColor.Text
        )
        OutlinedButton(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = CircleShape,
            border = BorderStroke(1.dp, DesignColor.Outline),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = DesignColor.Primary
            )
        ) {
            Text(
                text = stringResource(R.string.content_retry),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun UpdatingProfileRow() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = DesignColor.Primary
        )
        Text(
            text = stringResource(R.string.profile_updating),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = DesignColor.Muted
        )
    }
}

@Composable
private fun UnassessedLevelCard(onStartAssessment: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DesignColor.Surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.profile_speaking_profile_label),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = DesignColor.Muted
            )
            Text(
                text = stringResource(R.string.profile_unassessed_title),
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                color = DesignColor.Text
            )
            PathLevelBadge(level = null)
            Text(
                text = stringResource(R.string.profile_unassessed_prompt),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = DesignColor.Muted
            )
            Button(
                onClick = onStartAssessment,
                modifier = Modifier.height(48.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DesignColor.Primary,
                    contentColor = DesignColor.OnPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.profile_unassessed_cta),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun EstimatedLevelTonalCard(
    level: String,
    isPromoted: Boolean,
    promotedDate: String?,
    assessedDate: String?
) {
    val subtitle =
        when {
            isPromoted && promotedDate != null -> stringResource(R.string.profile_promoted_description, promotedDate)
            assessedDate != null -> stringResource(R.string.profile_assessed_description_with_date, assessedDate)
            else -> stringResource(R.string.profile_assessed_description)
        }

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
                text = stringResource(R.string.profile_estimated_level, level),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = DesignColor.Text
            )
            Text(
                text = subtitle,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = DesignColor.Muted
            )
        }
    }
}

@Composable
private fun SavedWordsNavRow(
    savedWordsState: SavedVocabularyCountState,
    onClick: () -> Unit
) {
    val label =
        when (savedWordsState) {
            is SavedVocabularyCountState.Counted ->
                if (savedWordsState.count > 0) {
                    stringResource(R.string.profile_saved_vocabulary_count, savedWordsState.count)
                } else {
                    stringResource(R.string.saved_vocab_title)
                }

            SavedVocabularyCountState.Counting -> stringResource(R.string.profile_saved_vocabulary_counting)
            SavedVocabularyCountState.Unknown -> stringResource(R.string.profile_saved_vocabulary_unknown)
        }

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector =
                    if (savedWordsState is SavedVocabularyCountState.Counted) Icons.Outlined.BookmarkAdded
                    else Icons.Outlined.BookmarkBorder,
                contentDescription = null,
                tint = DesignColor.Muted
            )
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = DesignColor.Text
            )
            if (savedWordsState is SavedVocabularyCountState.Counting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = DesignColor.Primary
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = DesignColor.Muted
                )
            }
        }
    }
}

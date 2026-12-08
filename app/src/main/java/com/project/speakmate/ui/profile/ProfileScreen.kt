package com.project.speakmate.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.components.assessment.AssessmentCriterionUiState
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.state.UserProfileLoadError
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.profile.components.ProfileHeader
import com.project.speakmate.ui.profile.components.ProfileIdentity
import com.project.speakmate.ui.profile.components.ProfileSkillCard
import com.project.speakmate.ui.profile.state.ProfileUiState
import com.project.speakmate.ui.theme.DesignColor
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
    onStartPlacement: () -> Unit = {}
) {
    val levelLabel =
        when (state.level) {
            SpeakingLevel.NOT_ASSESSED -> stringResource(R.string.profile_unassessed_label)
            SpeakingLevel.A1,
            SpeakingLevel.A2,
            SpeakingLevel.B1,
            SpeakingLevel.B2 -> state.level.name
            null -> ""
        }
    val promotedDate =
        remember(state.lastPromotedAtMillis) {
            state.lastPromotedAtMillis?.let { Date(it).toDateLabel() }
        }
    val assessedDate =
        remember(state.lastAssessedAtMillis) {
            state.lastAssessedAtMillis?.let { Date(it).toDateLabel() }
        }
    val description =
        when {
            state.level == null -> ""
            state.level == SpeakingLevel.NOT_ASSESSED -> stringResource(R.string.profile_unassessed_description)
            state.isPromoted && promotedDate != null ->
                stringResource(R.string.profile_promoted_description, promotedDate)
            else -> stringResource(R.string.profile_assessed_description)
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { ProfileHeader(onOpenSettings) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.isLoading) {
                item(key = "profile-loading", contentType = "profile-loading") { SpeakMateLoadingIndicator() }
                if (!state.hasLoaded) return@LazyColumn
            }
            if (state.isProfileLoadFailed) {
                item(key = "profile-load-error", contentType = "profile-load-error") {
                    if (state.hasLoaded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailText(text = stringResource(R.string.profile_stale_description))
                            SecondaryButton(stringResource(R.string.content_retry), onRetryProfile)
                        }
                    } else UserProfileLoadError(onRetryProfile)
                }
                if (!state.hasLoaded) return@LazyColumn
            }
            item(key = "profile-identity", contentType = "profile-identity") {
                ProfileIdentity(
                    displayName = state.displayName,
                    email = state.email,
                    avatarUrl = state.avatarUrl
                )
            }
            item(key = "profile-level-card", contentType = "profile-level-card") {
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
                            text = stringResource(R.string.profile_estimated_level, levelLabel),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DesignColor.Text
                        )
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted
                        )
                        if (!state.isPromoted && assessedDate != null && state.level != SpeakingLevel.NOT_ASSESSED) {
                            Text(
                                text = stringResource(R.string.profile_assessed_date, assessedDate),
                                style = MaterialTheme.typography.bodyMedium,
                                color = DesignColor.Muted
                            )
                        }
                        if (state.level == SpeakingLevel.NOT_ASSESSED) {
                            Spacer(Modifier.height(8.dp))
                            PrimaryButton(stringResource(R.string.profile_start_placement), onStartPlacement)
                        }
                    }
                }
            }
            item(key = "profile-saved-vocabulary", contentType = "profile-saved-vocabulary") {
                Surface(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onOpenVocabulary),
                    shape = RoundedCornerShape(12.dp),
                    color = DesignColor.Surface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkAdded,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = DesignColor.Primary
                            )
                            Text(
                                text =
                                    if (state.savedVocabularyCount != null) {
                                        stringResource(
                                            R.string.profile_saved_vocabulary_count,
                                            state.savedVocabularyCount
                                        )
                                    } else {
                                        stringResource(R.string.saved_vocab_title)
                                    },
                                style = MaterialTheme.typography.bodyLarge,
                                color = DesignColor.Text
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = DesignColor.Muted
                        )
                    }
                }
            }
            if (state.skills.isNotEmpty()) {
                item(key = "skills-heading", contentType = String::class) {
                    Text(
                        text = stringResource(R.string.profile_skills_heading),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = DesignColor.Text
                    )
                }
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

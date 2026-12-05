package com.project.speakmate.ui.training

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.components.PathCompletedSummaryCard
import com.project.speakmate.ui.training.components.PathFreePracticeCard
import com.project.speakmate.ui.training.components.TrainingGoalCard
import com.project.speakmate.ui.training.components.TrainingPathIntroduction
import com.project.speakmate.ui.training.components.TrainingPathLevelInformationBottomSheet
import com.project.speakmate.ui.training.components.TrainingPathNoticeDialog
import com.project.speakmate.ui.training.components.TrainingUnassessedContent
import com.project.speakmate.ui.training.state.TrainingActivityDestination
import com.project.speakmate.ui.training.state.TrainingContentStatus
import com.project.speakmate.ui.training.state.TrainingGoalUiState
import com.project.speakmate.ui.training.state.TrainingPathDialog
import com.project.speakmate.ui.training.state.TrainingPathFailure
import com.project.speakmate.ui.training.state.TrainingPathUiState
import com.project.speakmate.ui.training.state.TrainingProgressStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingPathScreen(
    state: TrainingPathUiState,
    onToggleGoal: (String) -> Unit,
    onOpenGoal: (String) -> Unit,
    onOpenUnit: (TrainingActivityDestination) -> Unit,
    onContinuePath: () -> Unit,
    onShowLevelInformation: () -> Unit,
    onRetry: () -> Unit,
    onStartPlacement: () -> Unit,
    onFreePractice: () -> Unit,
    onViewCompletedPath: () -> Unit,
    onDismissLevelInformation: () -> Unit,
    onDismissGoal: () -> Unit,
    onPrepareGoal: () -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier,
    onStartPromotion: () -> Unit = onViewCompletedPath,
    listState: LazyListState = rememberLazyListState()
) {
    when (state.activeDialog) {
        TrainingPathDialog.LevelInformation -> {
            TrainingPathLevelInformationBottomSheet(onDismiss = onDismissLevelInformation)
        }
        is TrainingPathDialog.Goal ->
            state.selectedGoal?.let { goal ->
                key(state.selectedGoalId) {
                    GoalDetailScreen(
                        state = goal,
                        onBack = onDismissGoal,
                        onOpenUnit = onOpenUnit,
                        onPrepareCurrentUnit = onPrepareGoal,
                        onReturnToPath = onDismissGoal
                    )
                }
            }
        null -> Unit
    }
    TrainingPathNoticeDialog(
        unit = state.previewUnit,
        notice = state.notice,
        onDismiss = onDismissNotice,
        onRetryUpdate = onRetry
    )

    val isStaleContent =
        state.status == TrainingContentStatus.CONTENT &&
            !state.isUnassessed &&
            state.isStale &&
            !state.isRefreshing

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.navigation_training),
                        style = MaterialTheme.typography.titleLarge,
                        color = DesignColor.Text
                    )
                },
                actions = {
                    IconButton(onClick = onShowLevelInformation) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.training_level_information_action),
                            tint = DesignColor.Text
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DesignColor.Background
                )
            )
        },
        bottomBar = {
            if (isStaleContent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DesignColor.Primary,
                            contentColor = DesignColor.OnPrimary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.training_refresh),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = onShowLevelInformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, DesignColor.Outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DesignColor.Primary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.training_level_info_title),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.status) {
                TrainingContentStatus.LOADING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = DesignColor.Primary
                        )
                        Text(
                            text = stringResource(R.string.training_loading_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted
                        )
                    }
                }

                TrainingContentStatus.ERROR -> {
                    val errorBody =
                        stringResource(
                            when (state.failure) {
                                TrainingPathFailure.PROFILE -> R.string.training_profile_error
                                TrainingPathFailure.UNCONFIGURED -> R.string.training_content_unconfigured
                                TrainingPathFailure.PROGRESS -> R.string.training_progress_invalid
                                TrainingPathFailure.CONTENT,
                                null -> R.string.training_error_dialog_description
                            }
                        )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                    ) {
                        AnimatedMascot(
                            animation = MascotAnimation.NETWORK_ERROR,
                            modifier = Modifier.size(160.dp)
                        )
                        Text(
                            text = stringResource(R.string.training_error_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = DesignColor.Text,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = errorBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.height(48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DesignColor.Primary,
                                contentColor = DesignColor.OnPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 24.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.content_retry),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                TrainingContentStatus.CONTENT -> {
                    if (state.isUnassessed) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item(key = "training-unassessed", contentType = "training-unassessed") {
                                TrainingUnassessedContent(
                                    onStartPlacement = onStartPlacement,
                                    onFreePractice = onFreePractice
                                )
                            }
                        }
                    } else if (isStaleContent) {
                        val cachedGoal =
                            state.goals.firstOrNull { it.status == TrainingProgressStatus.CURRENT }
                                ?: state.goals.firstOrNull()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item(key = "training-stale", contentType = "training-stale") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = DesignColor.Surface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.training_stale_badge),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DesignColor.Primary
                                        )
                                        Text(
                                            text = stringResource(R.string.training_stale_title),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = DesignColor.Text
                                        )
                                        Text(
                                            text = stringResource(R.string.training_stale_description),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = DesignColor.Muted
                                        )
                                    }
                                }
                            }
                            item(key = "training-introduction", contentType = "training-introduction") {
                                TrainingPathIntroduction(
                                    level = state.level,
                                    isPathCompleted = state.isPathCompleted,
                                    completedActivityCount = state.completedActivityCount,
                                    totalActivityCount = state.totalActivityCount,
                                    currentActivityTitle = state.currentActivityTitle,
                                    canContinue = false,
                                    isAssessmentReady = state.isAssessmentReady,
                                    isRefreshing = false,
                                    isStale = true,
                                    isOpeningActivity = false,
                                    onContinue = {},
                                    showCta = false
                                )
                            }
                            if (cachedGoal != null) {
                                item(key = cachedGoal.id, contentType = TrainingGoalUiState::class) {
                                    TrainingGoalCard(
                                        goal = cachedGoal,
                                        onToggle = { onToggleGoal(cachedGoal.id) },
                                        onOpenGoal = {},
                                        onOpenUnit = {},
                                        showDetailButton = false,
                                        forceCollapsed = true
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 48.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (state.isRefreshing) {
                                item(key = "training-refreshing", contentType = "training-refreshing") {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = CircleShape,
                                        color = DesignColor.Surface
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = DesignColor.Primary
                                            )
                                            Text(
                                                text = stringResource(R.string.training_refreshing),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = DesignColor.Muted
                                            )
                                        }
                                    }
                                }
                            }
                            item(key = "training-introduction", contentType = "training-introduction") {
                                TrainingPathIntroduction(
                                    level = state.level,
                                    isPathCompleted = state.isPathCompleted,
                                    completedActivityCount = state.completedActivityCount,
                                    totalActivityCount = state.totalActivityCount,
                                    currentActivityTitle = state.currentActivityTitle,
                                    canContinue = state.canContinue,
                                    isAssessmentReady = state.isAssessmentReady,
                                    isRefreshing = state.isRefreshing,
                                    isStale = state.isStale,
                                    isOpeningActivity = state.isOpeningActivity,
                                    onContinue = onContinuePath,
                                    onViewCompletedPath = onViewCompletedPath,
                                    onStartPromotion = onStartPromotion
                                )
                            }
                            item(key = "training-goals-heading", contentType = "training-goals-heading") {
                                Text(
                                    text = stringResource(R.string.training_goals_section_title),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = DesignColor.Text
                                )
                            }
                            if (state.isPathCompleted && state.goals.isNotEmpty()) {
                                item(key = "training-completed-summary", contentType = "training-completed-summary") {
                                    PathCompletedSummaryCard(
                                        completedCount = state.goals.count { it.status == TrainingProgressStatus.COMPLETED },
                                        totalCount = state.goals.size,
                                        onClick = onViewCompletedPath
                                    )
                                }
                            }
                            items(
                                items = state.goals,
                                key = { it.id },
                                contentType = { TrainingGoalUiState::class }
                            ) { goal ->
                                val onToggle = remember(goal.id, onToggleGoal) { { onToggleGoal(goal.id) } }
                                val onOpen = remember(goal.id, onOpenGoal) { { onOpenGoal(goal.id) } }
                                TrainingGoalCard(
                                    goal = goal,
                                    onToggle = onToggle,
                                    onOpenGoal = onOpen,
                                    onOpenUnit = onOpenUnit
                                )
                            }
                            item(key = "training-free-practice", contentType = "training-free-practice") {
                                PathFreePracticeCard(onClick = onFreePractice)
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.project.speakmate.ui.training.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.TrainingContentStatus

@Composable
fun GoalAssessmentPreparationStatusScreen(
    status: TrainingContentStatus,
    isLocked: Boolean,
    isRemoved: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onReturnToPath: () -> Unit,
    modifier: Modifier = Modifier,
    noticeContent: @Composable () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
    ) {
        BackAppBar(title = stringResource(R.string.goal_assessment_header), onBack = onBack)
        GoalAssessmentStatusContent(
            title = stringResource(
                when {
                    status == TrainingContentStatus.LOADING -> R.string.goal_assessment_loading_title
                    isRemoved -> R.string.goal_assessment_removed_title
                    isLocked -> R.string.goal_assessment_locked_title
                    else -> R.string.goal_assessment_load_error_title
                }
            ),
            description = stringResource(
                when {
                    status == TrainingContentStatus.LOADING -> R.string.goal_assessment_loading_description
                    isRemoved -> R.string.goal_assessment_removed_description
                    isLocked -> R.string.goal_assessment_locked
                    else -> R.string.goal_assessment_load_error_description
                }
            ),
            isLoading = status == TrainingContentStatus.LOADING,
            actionLabel = stringResource(
                if (isLocked || isRemoved) R.string.goal_assessment_return_to_path else R.string.content_retry
            ),
            onAction = when {
                status == TrainingContentStatus.LOADING -> null
                isLocked || isRemoved -> onReturnToPath
                else -> onRetry
            },
            modifier = Modifier.weight(1f)
        )
        noticeContent()
    }
}

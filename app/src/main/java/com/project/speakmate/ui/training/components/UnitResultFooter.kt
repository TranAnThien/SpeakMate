package com.project.speakmate.ui.training.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun UnitResultFooter(
    isPassed: Boolean,
    onContinuePath: () -> Unit,
    onReplayUnit: () -> Unit,
    onRetryUnit: () -> Unit,
    onReviewLesson: () -> Unit,
    modifier: Modifier = Modifier,
    hasSaveFailed: Boolean = false,
    onRetrySave: () -> Unit = {},
    isSaving: Boolean = false,
    isSaved: Boolean = false,
    canRetrySave: Boolean = true,
    isLastUnit: Boolean = false,
    isProcessing: Boolean = false,
    isReplay: Boolean = false
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(DesignColor.Background)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!isProcessing) PrimaryButton(
            text =
                stringResource(
                    when {
                        hasSaveFailed -> R.string.unit_result_retry_save
                        isReplay && isPassed && isSaved -> R.string.goal_assessment_return_to_path
                        isReplay && isPassed -> R.string.unit_result_replay
                        !isSaved && isLastUnit && isPassed -> R.string.unit_result_enter_goal_assessment
                        isPassed -> R.string.home_continue_path
                        else -> R.string.unit_result_retry
                    }
                ),
            onClick =
                when {
                    hasSaveFailed -> onRetrySave
                    isReplay && isPassed && !isSaved -> onReplayUnit
                    isPassed -> onContinuePath
                    else -> onRetryUnit
                },
            enabled = !isSaving && (if (hasSaveFailed) canRetrySave else isSaved)
        )
        if (!(isReplay && isPassed && isSaved)) SecondaryButton(
            text = stringResource(
                when {
                    !isSaved -> R.string.goal_assessment_return_to_path
                    isPassed -> R.string.unit_result_replay
                    else -> R.string.unit_result_review
                }
            ),
            onClick = when {
                !isSaved -> onContinuePath
                isPassed -> onReplayUnit
                else -> onReviewLesson
            }
        )
    }
}

package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun TrainingPathIntroduction(
    level: String,
    isPathCompleted: Boolean,
    completedActivityCount: Int,
    totalActivityCount: Int,
    currentActivityTitle: String,
    canContinue: Boolean,
    isAssessmentReady: Boolean,
    isRefreshing: Boolean,
    isStale: Boolean,
    isOpeningActivity: Boolean,
    onContinue: () -> Unit,
    onViewCompletedPath: () -> Unit = {},
    onStartPromotion: () -> Unit = onViewCompletedPath,
    showCta: Boolean = true,
    modifier: Modifier = Modifier
) {
    val nextLevel =
        if (isPathCompleted) runCatching { SpeakingLevel.valueOf(level) }.getOrNull()?.getNextLevel()
        else null
    val titleText =
        stringResource(
            when {
                isPathCompleted && level == SpeakingLevel.B2.name -> R.string.training_b2_completed_title
                isPathCompleted -> R.string.training_path_completed_title
                else -> R.string.training_progress_title
            },
            level,
            completedActivityCount,
            totalActivityCount
        )
    val progressFraction =
        if (totalActivityCount > 0) (completedActivityCount.toFloat() / totalActivityCount).coerceIn(0f, 1f)
        else 0f
    val captionText =
        if (isPathCompleted && nextLevel != null) {
            stringResource(R.string.training_completed_promote_caption, nextLevel.name)
        } else {
            currentActivityTitle.ifBlank { stringResource(R.string.training_progress_explanation) }
        }
    val ctaLabel =
        when {
            !showCta || isStale -> null
            isPathCompleted && nextLevel != null ->
                stringResource(R.string.path_completion_promote, nextLevel.name)
            isPathCompleted -> stringResource(R.string.training_view_completed_path)
            canContinue && isAssessmentReady -> stringResource(R.string.goal_assessment_header)
            canContinue -> stringResource(R.string.training_continue_lesson)
            else -> null
        }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DesignColor.Surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.training_your_path),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = DesignColor.Muted
            )
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge,
                color = DesignColor.Text
            )
            PathLevelBadge(level = level)
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = DesignColor.Primary,
                trackColor = DesignColor.SurfaceContainerHighest
            )
            Text(
                text = captionText,
                fontSize = 12.sp,
                color = DesignColor.Muted
            )
            if (ctaLabel != null) {
                Button(
                    onClick =
                        when {
                            isPathCompleted && nextLevel != null -> onStartPromotion
                            isPathCompleted -> onViewCompletedPath
                            else -> onContinue
                        },
                    enabled = !isRefreshing && !isStale && !isOpeningActivity,
                    modifier = Modifier.height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DesignColor.Primary,
                        contentColor = DesignColor.OnPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    if (isOpeningActivity) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = DesignColor.OnPrimary
                        )
                    } else {
                        Text(text = ctaLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

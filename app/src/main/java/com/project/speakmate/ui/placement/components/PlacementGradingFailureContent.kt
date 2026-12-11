package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation

@Composable
fun PlacementGradingFailureContent(
    headerTitle: String,
    title: String,
    description: String,
    onBack: () -> Unit,
    onRetryGrading: () -> Unit,
    modifier: Modifier = Modifier,
    isTimeLimitReached: Boolean = false
) {
    PlacementStateContent(
        title = title,
        description = description,
        headerTitle = headerTitle,
        isTimeLimitReached = isTimeLimitReached,
        onBack = onBack,
        modifier = modifier,
        illustration = {
            AnimatedMascot(animation = MascotAnimation.NETWORK_ERROR, modifier = Modifier.size(160.dp))
        },
        actions = {
            PrimaryButton(text = stringResource(R.string.assessment_retry_grading), onClick = onRetryGrading)
        }
    )
}

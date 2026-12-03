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
    onBack: () -> Unit,
    onRetryGrading: () -> Unit,
    modifier: Modifier = Modifier
) {
    PlacementStateContent(
        title = stringResource(R.string.assessment_retry_title),
        description = stringResource(R.string.assessment_retry_description),
        headerTitle = stringResource(R.string.placement_title),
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

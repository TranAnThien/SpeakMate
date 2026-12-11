package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.utils.AppConstant

@Composable
fun PlacementExpiredContent(onStartAgain: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlacementStateContent(
        title = stringResource(R.string.placement_expired_title),
        description =
            stringResource(
                R.string.placement_expired_description,
                AppConstant.ASSESSMENT_RETENTION_MILLIS /
                    (AppConstant.MILLIS_PER_SECOND * AppConstant.SECONDS_PER_MINUTE * AppConstant.MINUTES_PER_HOUR)
            ),
        statusLabel = stringResource(R.string.placement_expired_status),
        onBack = onBack,
        modifier = modifier,
        illustration = {
            AnimatedMascot(
                animation = MascotAnimation.CALL_MASCOT,
                marker = AppConstant.CALL_MASCOT_MUTED_MARKER,
                fallbackRes = R.drawable.img_call_muted,
                modifier = Modifier.size(160.dp)
            )
        },
        actions = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryButton(text = stringResource(R.string.recovery_start_again), onClick = onStartAgain)
                SecondaryButton(
                    text = stringResource(R.string.placement_later),
                    onClick = onBack,
                    isTonal = true
                )
            }
        }
    )
}

package com.project.speakmate.ui.call.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.project.speakmate.R
import com.project.speakmate.domain.model.ReassessmentStep
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.call.state.CallPresentation
import com.project.speakmate.ui.components.text.DetailText

@Composable
fun rememberReassessmentCallTitle(
    presentation: CallPresentation,
    activityIndex: Int?,
    activityLevel: SpeakingLevel?
): String {
    if (presentation == CallPresentation.CONNECTING || activityLevel == null) {
        return stringResource(R.string.promotion_header)
    }
    val promotedLevel = if (activityIndex == 1) activityLevel.getNextLevel() else activityLevel
    return if (promotedLevel == null) stringResource(R.string.promotion_header)
    else stringResource(R.string.promotion_call_title, promotedLevel.name)
}

@Composable
fun rememberReassessmentCallSubtitle(
    presentation: CallPresentation,
    activityIndex: Int?,
    activityLevel: SpeakingLevel?
): String {
    val nextLevel = activityLevel?.getNextLevel()
    return if (presentation == CallPresentation.CONNECTING && activityIndex == 1 &&
        activityLevel != null && nextLevel != null) {
        stringResource(R.string.promotion_call_connecting, activityLevel.name, nextLevel.name)
    } else stringResource(R.string.call_placement_active_subtitle)
}

@Composable
fun ReassessmentCallStep(activityIndex: Int?, activityLevel: SpeakingLevel?, modifier: Modifier = Modifier) {
    if (activityIndex == null || activityLevel == null) return
    val step = ReassessmentStep.entries.getOrNull(activityIndex - 1) ?: return
    DetailText(
        text = stringResource(
            when (step) {
                ReassessmentStep.CURRENT_CONFIRMATION -> R.string.promotion_call_current_confirmation
                ReassessmentStep.NEXT_PROBE -> R.string.promotion_next_probe_title
                ReassessmentStep.NEXT_CONFIRMATION -> R.string.promotion_next_confirmation_title
            },
            activityLevel.name
        ),
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

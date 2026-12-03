package com.project.speakmate.ui.call.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R

@Composable
fun rememberCallUnitReplayLabel(
    activityIndex: Int?,
    goalNumber: Int? = null
): String = when {
    goalNumber != null && activityIndex != null -> stringResource(
        id = R.string.call_unit_replay_goal_subtitle,
        formatArgs = arrayOf(goalNumber, activityIndex)
    )
    activityIndex != null -> stringResource(R.string.call_unit_replay_subtitle, activityIndex)
    else -> stringResource(R.string.call_unit_replay_fallback)
}

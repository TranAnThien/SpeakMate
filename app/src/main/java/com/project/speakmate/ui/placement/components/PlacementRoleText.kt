package com.project.speakmate.ui.placement.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.domain.model.PlacementRole

@Composable
fun rememberPlacementRoleLabel(role: PlacementRole?): String = stringResource(
    when (role) {
        PlacementRole.INITIAL, null -> R.string.placement_role_initial
        PlacementRole.PROBE -> R.string.placement_role_probe
        PlacementRole.CONFIRMATION -> R.string.placement_role_confirmation
    }
)

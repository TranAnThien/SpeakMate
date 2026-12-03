package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun PlacementSaveStatusCard(
    level: SpeakingLevel,
    isResultSaved: Boolean,
    hasSaveFailed: Boolean,
    modifier: Modifier = Modifier
) {
    SpeakMateCard(
        modifier = modifier,
        backgroundColor = DesignColor.SurfaceContainer,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TitleText(
            text = stringResource(
                when {
                    hasSaveFailed -> R.string.placement_save_level_failed_title
                    !isResultSaved -> R.string.placement_saving_level_title
                    else -> R.string.placement_level_path_ready
                },
                level.name
            )
        )
        DetailText(
            text = stringResource(
                when {
                    hasSaveFailed -> R.string.placement_save_level_failed_description
                    !isResultSaved -> R.string.placement_saving_level_description
                    level == SpeakingLevel.A1 -> R.string.placement_path_a1_description
                    level == SpeakingLevel.A2 -> R.string.placement_path_a2_description
                    level == SpeakingLevel.B1 -> R.string.placement_path_b1_description
                    else -> R.string.placement_path_b2_description
                },
                level.name
            )
        )
    }
}

package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun UnitResultSaveStatusCard(
    isSaved: Boolean,
    isSaving: Boolean,
    hasSaveFailed: Boolean,
    description: String,
    modifier: Modifier = Modifier,
    isSavedReplay: Boolean = false
) {
    val hasFailure = hasSaveFailed && !isSaving
    val statusColor = when {
        hasFailure -> DesignColor.OnErrorContainer
        isSaved -> DesignColor.OnSuccessContainer
        else -> DesignColor.OnPrimaryContainer
    }
    SpeakMateCard(
        modifier = modifier,
        backgroundColor = when {
            hasFailure -> DesignColor.ErrorSurface
            isSaved -> DesignColor.SuccessContainer
            else -> DesignColor.PrimaryContainer
        },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isSaved && !hasFailure) {
                SpeakMateLoadingIndicator(size = 18.dp, strokeWidth = 1.dp)
            } else {
                Icon(
                    painter = painterResource(
                        if (hasFailure) R.drawable.ic_placement_info else R.drawable.ic_placement_passed
                    ),
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            TitleText(
                text = stringResource(
                    when {
                        hasFailure -> R.string.unit_result_save_unconfirmed
                        isSaved && isSavedReplay -> R.string.unit_result_replay_saved_status
                        isSaved -> R.string.practice_summary_saved_status
                        else -> R.string.unit_result_awaiting_save
                    }
                ),
                color = statusColor
            )
        }
        DetailText(text = description, color = statusColor)
    }
}

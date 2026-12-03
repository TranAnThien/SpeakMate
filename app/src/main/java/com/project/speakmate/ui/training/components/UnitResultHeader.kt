package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.header.ContentPageHeader

@Composable
fun UnitResultHeader(
    title: String,
    unitNumber: Int,
    isReplay: Boolean,
    isProcessing: Boolean,
    isUnavailable: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isReplay && !isUnavailable) {
        if (!isProcessing) {
            ContentPageHeader(
                title = if (title.isNotBlank()) {
                    stringResource(R.string.unit_result_named_replay_header, title)
                } else stringResource(R.string.unit_result_replay_header),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                modifier = modifier
            )
        }
    } else {
        BackAppBar(
            title = when {
                isUnavailable -> stringResource(R.string.unit_result_header)
                title.isNotBlank() -> stringResource(R.string.unit_result_named_header, title)
                unitNumber > 0 -> stringResource(R.string.unit_result_numbered_header, unitNumber)
                else -> stringResource(R.string.unit_result_header)
            },
            onBack = onBack,
            modifier = modifier
        )
    }
}

package com.project.speakmate.ui.components.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.project.speakmate.ui.components.StatusBadge
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText

@Composable
fun AssessmentCriterionCard(
    title: String,
    description: String,
    statusLabel: String,
    statusColor: Color,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 16.dp
) {
    val isStacked = LocalDensity.current.fontScale > 1f
    SpeakMateCard(modifier = modifier, contentPadding = contentPadding) {
        if (isStacked) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AssessmentCriterionDescription(title, description)
                StatusBadge(text = statusLabel, color = statusColor)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssessmentCriterionDescription(
                    title = title,
                    description = description,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(text = statusLabel, color = statusColor)
            }
        }
    }
}

@Composable
private fun AssessmentCriterionDescription(title: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TitleText(text = title)
        DetailText(text = description)
    }
}

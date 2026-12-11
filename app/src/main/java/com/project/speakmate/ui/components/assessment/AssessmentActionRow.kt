package com.project.speakmate.ui.components.assessment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun AssessmentActionRow(
    text: String,
    status: AssessmentActionStatus,
    statusLabel: String,
    modifier: Modifier = Modifier,
    iconBackground: Color? = null
) {
    val iconRes =
        when (status) {
            AssessmentActionStatus.PASSED -> R.drawable.ic_placement_passed
            AssessmentActionStatus.NOT_PASSED -> R.drawable.ic_placement_failed
            AssessmentActionStatus.NOT_EVALUATED -> R.drawable.ic_training_result_unknown
        }
    val statusColor =
        when (status) {
            AssessmentActionStatus.PASSED -> DesignColor.Success
            AssessmentActionStatus.NOT_PASSED -> DesignColor.Error
            AssessmentActionStatus.NOT_EVALUATED -> DesignColor.Muted
        }
    val resolvedBackground =
        iconBackground
            ?: when (status) {
                AssessmentActionStatus.PASSED -> DesignColor.SuccessContainer
                AssessmentActionStatus.NOT_PASSED -> DesignColor.ErrorSurface
                AssessmentActionStatus.NOT_EVALUATED -> DesignColor.Surface
            }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(24.dp).background(resolvedBackground, CircleShape), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = statusColor
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DetailText(text = text, color = DesignColor.Text)
            DetailText(text = statusLabel, color = statusColor)
        }
    }
}

package com.project.speakmate.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.utils.AppConstant

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape
) {
    CaptionText(
        text = text,
        style = DesignTypography.Badge,
        color = color,
        modifier =
            modifier
                .background(color.copy(alpha = AppConstant.STATUS_CONTAINER_ALPHA), shape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

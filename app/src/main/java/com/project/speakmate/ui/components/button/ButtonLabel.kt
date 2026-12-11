package com.project.speakmate.ui.components.button

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun ButtonLabel(text: String) {
    DetailText(
        text = text,
        style = DesignTypography.Button,
        color = LocalContentColor.current,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

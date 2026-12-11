package com.project.speakmate.ui.components.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun HighlightTextCard(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = DesignColor.Surface,
    textColor: Color = DesignColor.Muted,
    contentSpacing: Dp = 4.dp
) {
    SpeakMateCard(
        modifier = modifier,
        backgroundColor = backgroundColor,
        verticalArrangement = Arrangement.spacedBy(contentSpacing)
    ) {
        TitleText(text = title)
        DetailText(text = text, color = textColor)
    }
}

@Composable
fun HighlightTextCard(
    title: String,
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    backgroundColor: Color = DesignColor.Surface,
    textColor: Color = DesignColor.Muted,
    contentSpacing: Dp = 12.dp
) {
    SpeakMateCard(
        modifier = modifier,
        backgroundColor = backgroundColor,
        verticalArrangement = Arrangement.spacedBy(contentSpacing)
    ) {
        TitleText(text = title)
        Text(text = text, style = DesignTypography.Detail, color = textColor)
    }
}

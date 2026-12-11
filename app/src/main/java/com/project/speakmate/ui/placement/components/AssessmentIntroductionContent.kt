package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.text.BodyText
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.HeadingText
import com.project.speakmate.ui.components.text.TitleText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun AssessmentIntroductionContent(
    appBarTitle: String,
    eyebrow: String,
    title: String,
    overviewTitle: String,
    overviewDescription: String,
    onBack: () -> Unit,
    detailCardContent: @Composable ColumnScope.() -> Unit,
    extraContent: @Composable ColumnScope.() -> Unit,
    footerContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    contentSpacing: Dp = 16.dp,
    footerBackground: Color = Color.Transparent,
    footerPadding: PaddingValues = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp)
) {
    Column(modifier.fillMaxSize().background(DesignColor.Background)) {
        BackAppBar(appBarTitle, onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(contentSpacing)
        ) {
            CaptionText(text = eyebrow, style = DesignTypography.Label)
            HeadingText(text = title)
            SpeakMateCard(
                modifier =
                    Modifier.fillMaxWidth()
                        .border(width = 1.dp, color = DesignColor.Border, shape = RoundedCornerShape(16.dp)),
                contentPadding = 16.dp,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TitleText(text = overviewTitle)
                BodyText(text = overviewDescription, color = DesignColor.Muted)
            }
            SpeakMateCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = DesignColor.SurfaceContainer,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = detailCardContent
            )
            extraContent()
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(footerBackground)
                .padding(footerPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = footerContent
        )
    }
}

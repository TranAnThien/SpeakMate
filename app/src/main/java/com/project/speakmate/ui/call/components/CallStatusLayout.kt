package com.project.speakmate.ui.call.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.header.ContentPageHeader
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.state.StatusContent
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.utils.AppConstant

@Composable
fun CallStatusLayout(
    screenTitle: String,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    marker: String = AppConstant.CALL_MASCOT_IDLE_MARKER,
    status: String = "",
    mascotSize: Dp = 200.dp,
    background: Color = DesignColor.RoutingBackground,
    headerPadding: PaddingValues = PaddingValues(start = 16.dp, top = 32.dp, end = 16.dp),
    contentSpacing: Dp = 8.dp,
    descriptionColor: Color = DesignColor.Muted,
    illustration: (@Composable ColumnScope.() -> Unit)? = null,
    footer: @Composable ColumnScope.() -> Unit = {},
    actions: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(background)
    ) {
        ContentPageHeader(
            title = screenTitle,
            contentPadding = headerPadding
        )
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val contentHeight = maxHeight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = contentHeight)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                StatusContent(
                    title = title,
                    description = description,
                    modifier = Modifier.fillMaxWidth(),
                    titleStyle = DesignTypography.SectionTitle,
                    titleTextAlign = TextAlign.Center,
                    descriptionColor = descriptionColor,
                    descriptionTextAlign = TextAlign.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(contentSpacing),
                    illustration = {
                        if (illustration != null) {
                            illustration()
                        } else {
                            AnimatedMascot(
                                animation = MascotAnimation.CALL_MASCOT,
                                marker = marker,
                                fallbackRes = when (marker) {
                                    AppConstant.CALL_MASCOT_MUTED_MARKER -> R.drawable.img_call_muted
                                    AppConstant.CALL_MASCOT_ERROR_MARKER -> R.drawable.img_call_error
                                    else -> R.drawable.img_placement_mascot
                                },
                                modifier = Modifier.padding(bottom = 8.dp).size(mascotSize)
                            )
                            if (status.isNotEmpty()) {
                                CaptionText(text = status, color = DesignColor.Primary)
                            }
                        }
                    },
                    actions = {
                        if (actions != null) {
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                content = actions
                            )
                        }
                    }
                )
            }
        }
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            content = footer
        )
    }
}

package com.project.speakmate.ui.training.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.image.ScenarioImage
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.HeadingText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.ui.training.state.PreparationModuleUiState
import com.project.speakmate.ui.training.state.PreparationOverviewUiState
import com.project.speakmate.ui.training.state.PreparationSection

@Composable
fun PreparationOverviewContent(
    overview: PreparationOverviewUiState,
    eyebrow: String,
    unitTitle: String,
    onSelectSection: (PreparationSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScenarioImage(
            imageUrl = overview.imageUrl,
            modifier = Modifier
                .fillMaxWidth()
                .height(214.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CaptionText(text = eyebrow, style = DesignTypography.Label)
            HeadingText(text = unitTitle, style = DesignTypography.PageTitle, color = DesignColor.Text)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = DesignColor.Surface,
            border = BorderStroke(1.dp, DesignColor.Border)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.preparation_communicative_focus),
                    style = DesignTypography.Body.copy(fontWeight = FontWeight.SemiBold),
                    color = DesignColor.Text
                )
                DetailText(text = overview.communicativeFocus, color = DesignColor.Muted)
            }
        }

        if (overview.requiredActions.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = DesignColor.SurfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.preparation_required_actions),
                        style = DesignTypography.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = DesignColor.Text
                    )
                    overview.requiredActions.forEach { action ->
                        DetailText(text = "• $action", color = DesignColor.Muted)
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.preparation_modules_heading),
            style = DesignTypography.Body.copy(fontWeight = FontWeight.Medium),
            color = DesignColor.Text,
            modifier = Modifier.padding(top = 4.dp)
        )

        overview.modules.forEach { module ->
            key(module.section) {
                val onOpen = remember(module.section, onSelectSection) { { onSelectSection(module.section) } }
                PreparationModuleCard(module, onOpen)
            }
        }
    }
}

@Composable
private fun PreparationModuleCard(module: PreparationModuleUiState, onOpen: () -> Unit) {
    val sectionTitle =
        stringResource(
            when (module.section) {
                PreparationSection.VOCABULARY -> R.string.preparation_vocabulary
                PreparationSection.GRAMMAR -> R.string.preparation_grammar
                else -> R.string.preparation_patterns
            }
        )
    val countLabel =
        pluralStringResource(
            when (module.section) {
                PreparationSection.VOCABULARY -> R.plurals.preparation_vocabulary_items
                PreparationSection.GRAMMAR -> R.plurals.preparation_grammar_items
                else -> R.plurals.preparation_pattern_items
            },
            module.itemCount,
            module.itemCount
        )
    Surface(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter =
                    painterResource(
                        when (module.section) {
                            PreparationSection.VOCABULARY -> R.drawable.ic_training_preparation_vocabulary
                            PreparationSection.GRAMMAR -> R.drawable.ic_placement_range
                            PreparationSection.SENTENCE_PATTERNS -> R.drawable.ic_training_preparation_patterns
                            PreparationSection.OVERVIEW -> R.drawable.ic_training_preparation_vocabulary
                        }
                    ),
                contentDescription = null,
                colorFilter = ColorFilter.tint(DesignColor.Primary),
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$sectionTitle · $countLabel",
                    style = DesignTypography.Body,
                    color = DesignColor.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (module.preview.isNotBlank()) {
                    DetailText(
                        text = module.preview,
                        color = DesignColor.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = DesignColor.Muted
            )
        }
    }
}

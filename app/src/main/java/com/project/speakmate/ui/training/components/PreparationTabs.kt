package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.ui.training.state.PreparationSection

@Composable
fun PreparationTabs(
    selectedSection: PreparationSection,
    onSelectSection: (PreparationSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        PrimaryTabRow(
            selectedTabIndex = selectedSection.ordinal,
            containerColor = DesignColor.Surface,
            divider = {},
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(selectedSection.ordinal),
                    width = 64.dp,
                    height = 3.dp,
                    color = DesignColor.Primary,
                    shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                )
            }
        ) {
            PreparationSection.entries.forEach { section ->
                key(section) {
                    val selected = section == selectedSection
                    val onSelect = remember(section, onSelectSection) { { onSelectSection(section) } }
                    Tab(
                        selected = selected,
                        onClick = onSelect,
                        modifier = Modifier.height(48.dp),
                        text = {
                            Text(
                                text = stringResource(
                                    when (section) {
                                        PreparationSection.OVERVIEW -> R.string.preparation_overview
                                        PreparationSection.VOCABULARY -> R.string.preparation_vocabulary
                                        PreparationSection.GRAMMAR -> R.string.preparation_grammar
                                        PreparationSection.SENTENCE_PATTERNS -> R.string.preparation_patterns
                                    }
                                ),
                                style = DesignTypography.Badge,
                                color = if (selected) DesignColor.Primary else DesignColor.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = DesignColor.Border)
    }
}

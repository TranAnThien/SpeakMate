package com.project.speakmate.ui.practice.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.components.assessment.rememberSpeakingLevelLabel
import com.project.speakmate.ui.components.image.ScenarioImage
import com.project.speakmate.ui.practice.state.ScenarioItemUiState
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun ScenarioCard(scenario: ScenarioItemUiState, onSelectScenario: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onSelectScenario),
        shape = RoundedCornerShape(16.dp),
        color = DesignColor.Surface
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScenarioImage(
                imageUrl = scenario.imageUrl,
                modifier = Modifier.size(72.dp),
                isCompact = true,
                shape = RoundedCornerShape(12.dp)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = scenario.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DesignColor.Text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (scenario.description.isNotBlank()) {
                    Text(
                        text = scenario.description,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = DesignColor.Muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val level = scenario.suggestedLevel
                val minutes = scenario.estimatedDurationMinutes
                val metadata =
                    when {
                        level != null && minutes != null ->
                            pluralStringResource(
                                R.plurals.practice_level_duration,
                                minutes,
                                rememberSpeakingLevelLabel(level),
                                minutes
                            )
                        level != null -> rememberSpeakingLevelLabel(level)
                        minutes != null -> pluralStringResource(R.plurals.practice_duration_minutes, minutes, minutes)
                        else -> ""
                    }
                if (metadata.isNotBlank()) {
                    Text(
                        text = metadata,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = DesignColor.Primary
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

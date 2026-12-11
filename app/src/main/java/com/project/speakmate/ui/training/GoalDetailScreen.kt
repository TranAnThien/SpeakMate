package com.project.speakmate.ui.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.components.TrainingUnitRow
import com.project.speakmate.ui.training.state.GoalDetailUiState
import com.project.speakmate.ui.training.state.TrainingActivityDestination
import com.project.speakmate.ui.training.state.TrainingProgressStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    state: GoalDetailUiState,
    onBack: () -> Unit,
    onOpenUnit: (TrainingActivityDestination) -> Unit,
    onPrepareCurrentUnit: () -> Unit,
    onReturnToPath: () -> Unit,
    modifier: Modifier = Modifier
) {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val maxSheetHeight = with(LocalDensity.current) { (windowHeight * 0.62f).toDp() }
    ModalBottomSheet(
        onDismissRequest = onBack,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DesignColor.SurfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = DesignColor.Muted) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = state.title.ifBlank { stringResource(R.string.training_goal_detail_title) },
                style = MaterialTheme.typography.titleLarge,
                color = DesignColor.Text,
                textAlign = TextAlign.Center
            )

            if (!state.isConfigured || !state.hasUnits) {
                Surface(
                    modifier = Modifier.size(160.dp),
                    shape = CircleShape,
                    color = DesignColor.PrimaryContainer
                ) {}

                Text(
                    text = stringResource(R.string.training_goal_unconfigured_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = DesignColor.Text,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.training_goal_unconfigured_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = DesignColor.Muted,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onReturnToPath,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DesignColor.Primary,
                        contentColor = DesignColor.OnPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.content_close),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else if (state.units.size == 1 && state.units.first().isAssessment) {
                Text(
                    text = stringResource(R.string.training_assessment_only_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = DesignColor.Text,
                    textAlign = TextAlign.Center
                )
                Text(
                    text =
                        if (state.isLocked) stringResource(R.string.training_locked_explanation)
                        else stringResource(R.string.training_assessment_only_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = DesignColor.Muted,
                    textAlign = TextAlign.Center
                )
                if (state.isStale) {
                    Text(
                        text = stringResource(R.string.training_stale_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DesignColor.ResultWarning,
                        textAlign = TextAlign.Center
                    )
                }
                if (state.canPrepareCurrentUnit) {
                    Button(
                        onClick = onPrepareCurrentUnit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DesignColor.Primary,
                            contentColor = DesignColor.OnPrimary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.training_view_assessment),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DesignColor.SecondaryContainer,
                            contentColor = DesignColor.OnSecondaryContainer
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.content_close),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            } else {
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
                            text =
                                stringResource(
                                    if (state.isLocked) R.string.training_goal_locked_summary_title
                                    else R.string.training_goal_outcome
                                ),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DesignColor.Text
                        )
                        Text(
                            text =
                                if (state.isLocked) stringResource(R.string.training_locked_explanation)
                                else state.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted
                        )
                        if (state.isStale) {
                            Text(
                                text = stringResource(R.string.training_stale_description),
                                style = MaterialTheme.typography.bodyMedium,
                                color = DesignColor.ResultWarning
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = DesignColor.Surface
                ) {
                    Column {
                        state.units.forEach { unit ->
                            val onOpen =
                                remember(unit.destination, onOpenUnit) {
                                    {
                                        unit.destination?.let(onOpenUnit)
                                        Unit
                                    }
                                }
                            TrainingUnitRow(unit = unit, onOpen = onOpen)
                        }
                    }
                }

                if (state.canPrepareCurrentUnit) {
                    val currentUnit = state.units.firstOrNull { it.status == TrainingProgressStatus.CURRENT }
                    val ctaText =
                        when {
                            currentUnit?.isAssessment == true ->
                                stringResource(R.string.training_prepare_assessment)
                            currentUnit != null -> {
                                val shortTitle =
                                    Regex("^Unit\\s+\\d+", RegexOption.IGNORE_CASE)
                                        .find(currentUnit.title.trim())
                                        ?.value
                                        ?: currentUnit.title
                                            .substringBefore("·")
                                            .substringBefore(":")
                                            .substringBefore(" - ")
                                            .trim()
                                if (shortTitle.isNotEmpty()) {
                                    stringResource(R.string.training_prepare_unit_named, shortTitle)
                                } else {
                                    stringResource(R.string.training_prepare_current)
                                }
                            }
                            state.isCompleted -> stringResource(R.string.training_retry_assessment)
                            else -> stringResource(R.string.training_prepare_current)
                        }
                    Button(
                        onClick = onPrepareCurrentUnit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DesignColor.Primary,
                            contentColor = DesignColor.OnPrimary
                        )
                    ) {
                        Text(
                            text = ctaText,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DesignColor.SecondaryContainer,
                            contentColor = DesignColor.OnSecondaryContainer
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.content_close),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

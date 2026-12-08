package com.project.speakmate.ui.components.state

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieConstants
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.card.SpeakMateCard
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography
import com.project.speakmate.utils.AppConstant

@Composable
fun AssessmentPendingContent(
    onBack: () -> Unit,
    onRetryGrading: () -> Unit,
    onSaveUnassessed: (() -> Unit)?,
    title: String,
    modifier: Modifier = Modifier
) {
    if (onSaveUnassessed != null) {
        Surface(modifier = modifier.fillMaxSize(), color = DesignColor.Surface) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 32.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = DesignColor.Text,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                ) {
                    AnimatedMascot(
                        animation = MascotAnimation.CALL_MASCOT,
                        marker = AppConstant.CALL_MASCOT_MUTED_MARKER,
                        fallbackRes = R.drawable.img_call_muted,
                        iterations = LottieConstants.IterateForever,
                        modifier = Modifier.size(184.dp),
                    )
                    Surface(shape = CircleShape, color = DesignColor.WarningContainer) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = DesignColor.Text,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.assessment_pending_title),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = DesignColor.OnWarningContainer,
                            )
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.assessment_pending_heading),
                            style = MaterialTheme.typography.headlineSmall,
                            color = DesignColor.Text,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.assessment_pending_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = onRetryGrading,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DesignColor.Primary,
                                contentColor = DesignColor.OnPrimary,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.assessment_retry_grading),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        OutlinedButton(
                            onClick = onSaveUnassessed,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, DesignColor.Outline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DesignColor.Primary),
                        ) {
                            Text(
                                text = stringResource(R.string.assessment_save_unassessed),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
        return
    }
    Column(modifier.fillMaxSize().background(DesignColor.Background)) {
        BackAppBar(title, onBack)
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            SpeakMateCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                StatusContent(
                    title = stringResource(R.string.assessment_retry_title),
                    titleStyle = DesignTypography.Heading,
                    titleColor = DesignColor.Text,
                    titleTextAlign = TextAlign.Center,
                    description = stringResource(R.string.assessment_retry_description),
                    descriptionStyle = DesignTypography.Body,
                    descriptionColor = DesignColor.Muted,
                    descriptionTextAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    illustration = { AssessmentRetryMascot(Modifier.size(160.dp)) }
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(stringResource(R.string.assessment_retry_grading), onRetryGrading)
        }
    }
}

@Composable
private fun AssessmentRetryMascot(modifier: Modifier = Modifier) {
    AnimatedMascot(animation = MascotAnimation.NETWORK_ERROR, modifier = modifier)
}

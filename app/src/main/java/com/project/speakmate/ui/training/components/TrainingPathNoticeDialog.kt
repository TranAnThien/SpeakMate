package com.project.speakmate.ui.training.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.window.Dialog
import com.project.speakmate.R
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.state.TrainingPathNotice
import com.project.speakmate.ui.training.state.TrainingUnitUiState

@Composable
fun TrainingPathNoticeDialog(
    unit: TrainingUnitUiState?,
    notice: TrainingPathNotice?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryUpdate: () -> Unit = onDismiss
) {
    if (notice == null) return
    when (notice) {
        TrainingPathNotice.LOCKED -> {
            Dialog(onDismissRequest = onDismiss) {
                Surface(
                    modifier = modifier.widthIn(min = 280.dp, max = 304.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = DesignColor.SurfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.training_locked_dialog_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = DesignColor.Text
                        )
                        Text(
                            text = stringResource(R.string.training_locked_dialog_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Text
                        )
                        Button(
                            onClick = onDismiss,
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
                    }
                }
            }
        }

        TrainingPathNotice.STALE -> {
            val unitTitle = unit?.title?.takeIf { it.isNotBlank() }
            val body =
                if (unitTitle != null) stringResource(R.string.training_stale_dialog_body, unitTitle)
                else stringResource(R.string.training_stale_dialog_body_generic)
            Dialog(onDismissRequest = onDismiss) {
                Surface(
                    modifier = modifier.widthIn(min = 280.dp, max = 304.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = DesignColor.SurfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.training_stale_dialog_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = DesignColor.Text,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignColor.Muted,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.height(48.dp),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, DesignColor.Outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = DesignColor.Primary
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.content_close),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onRetryUpdate()
                                },
                                modifier = Modifier.height(48.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DesignColor.Primary,
                                    contentColor = DesignColor.OnPrimary
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.training_refresh),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

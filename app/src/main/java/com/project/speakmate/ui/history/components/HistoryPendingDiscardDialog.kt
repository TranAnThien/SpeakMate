package com.project.speakmate.ui.history.components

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.project.speakmate.R
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun HistoryPendingDiscardDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    sessionName: String = ""
) {
    val description =
        if (sessionName.isNotBlank()) {
            stringResource(R.string.history_discard_named_description, sessionName)
        } else {
            stringResource(R.string.history_discard_description)
        }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(min = 280.dp, max = 304.dp),
            shape = RoundedCornerShape(28.dp),
            color = DesignColor.SurfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(top = 32.dp, start = 24.dp, end = 24.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.history_discard_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = DesignColor.Text,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = description,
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
                            text = stringResource(R.string.history_discard_keep),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DesignColor.Error,
                            contentColor = DesignColor.OnPrimary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.history_recovery_discard),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

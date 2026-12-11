package com.project.speakmate.ui.profile.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.project.speakmate.R
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun SignOutConfirmationDialog(
    onConfirmSignOut: () -> Unit,
    onCancelSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    pendingCompletionCount: Int? = null,
    previousPendingCompletionCount: Int? = null
) {
    if (pendingCompletionCount == 0) {
        DefaultSignOutConfirmDialog(
            onDismiss = onCancelSignOut,
            onConfirmSignOut = onConfirmSignOut,
            modifier = modifier
        )
        return
    }

    val hasPendingIncrease =
        previousPendingCompletionCount != null &&
            pendingCompletionCount != null &&
            pendingCompletionCount > previousPendingCompletionCount

    val title =
        when {
            hasPendingIncrease -> stringResource(R.string.settings_pending_increased_title, pendingCompletionCount)
            pendingCompletionCount != null ->
                pluralStringResource(R.plurals.settings_pending_sessions_title, pendingCompletionCount, pendingCompletionCount)
            else -> stringResource(R.string.settings_pending_unknown_title)
        }
    val body =
        when {
            hasPendingIncrease ->
                stringResource(
                    R.string.settings_pending_increased_description,
                    previousPendingCompletionCount,
                    pendingCompletionCount
                )
            pendingCompletionCount != null -> stringResource(R.string.settings_pending_sessions_body)
            else -> stringResource(R.string.settings_pending_unknown_body)
        }

    Dialog(onDismissRequest = onCancelSignOut) {
        Surface(
            modifier = modifier.widthIn(min = 280.dp, max = 304.dp),
            shape = RoundedCornerShape(28.dp),
            color = DesignColor.SurfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_sign_out_eyebrow),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = DesignColor.Primary
                    )
                    Text(
                        text = title,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DesignColor.Text
                    )
                    Text(
                        text = body,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = DesignColor.Muted
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCancelSignOut,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, DesignColor.Outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DesignColor.Primary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.settings_stay_signed_in),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Button(
                        onClick = onConfirmSignOut,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DesignColor.Error,
                            contentColor = DesignColor.OnError
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.settings_discard_pending_sign_out),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DefaultSignOutConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = modifier.widthIn(min = 280.dp, max = 304.dp),
            shape = RoundedCornerShape(28.dp),
            color = DesignColor.SurfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(start = 24.dp, top = 32.dp, end = 24.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_sign_out_confirmation_title),
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = DesignColor.Text,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.settings_sign_out_confirmation_description),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = DesignColor.Muted,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        border = BorderStroke(1.dp, DesignColor.Outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DesignColor.Primary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.settings_cancel_sign_out),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onConfirmSignOut,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DesignColor.Error,
                            contentColor = DesignColor.OnError
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.settings_sign_out),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

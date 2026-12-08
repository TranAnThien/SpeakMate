package com.project.speakmate.ui.call.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun CallExitNoticeCard(message: String, modifier: Modifier = Modifier) {
    Snackbar(
        modifier = modifier.padding(horizontal = 16.dp),
        shape = RoundedCornerShape(4.dp),
        containerColor = DesignColor.Text,
        contentColor = DesignColor.Surface
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium)
    }
}

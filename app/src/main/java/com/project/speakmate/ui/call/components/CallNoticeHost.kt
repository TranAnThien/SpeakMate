package com.project.speakmate.ui.call.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.project.speakmate.ui.components.text.BodyText
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun CallNoticeHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            modifier = Modifier.padding(horizontal = 16.dp),
            shape = RoundedCornerShape(4.dp),
            containerColor = DesignColor.Text,
            contentColor = DesignColor.Surface
        ) {
            BodyText(text = data.visuals.message, color = DesignColor.Surface)
        }
    }
}

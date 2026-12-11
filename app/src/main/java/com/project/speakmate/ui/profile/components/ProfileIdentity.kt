package com.project.speakmate.ui.profile.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.components.image.UserAvatar
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun ProfileIdentity(displayName: String, email: String, avatarUrl: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UserAvatar(
            photoUrl = avatarUrl,
            size = 80.dp,
            placeholderSize = 40.dp,
            placeholderTint = ColorFilter.tint(DesignColor.Muted),
            emptyBackground = DesignColor.SurfaceContainerHigh
        )

        Text(
            text = displayName.ifEmpty { stringResource(R.string.profile_default_display_name) },
            fontSize = 24.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            color = DesignColor.Text,
            textAlign = TextAlign.Center
        )
        if (email.isNotBlank()) {
            Text(
                text = email,
                style = MaterialTheme.typography.bodyMedium,
                color = DesignColor.Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

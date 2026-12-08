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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.image.UserAvatar
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun ProfileIdentity(displayName: String, email: String, avatarUrl: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UserAvatar(
            photoUrl = avatarUrl,
            size = 80.dp,
            placeholderSize = 40.dp,
            placeholderTint = ColorFilter.tint(DesignColor.OnPrimaryContainer),
            emptyBackground = DesignColor.PrimaryContainer
        )

        Text(
            text = displayName.ifEmpty { stringResource(R.string.profile_default_display_name) },
            style = MaterialTheme.typography.headlineSmall,
            color = DesignColor.Text,
            textAlign = TextAlign.Center
        )
        Text(
            text = email,
            style = MaterialTheme.typography.bodyMedium,
            color = DesignColor.Muted,
            textAlign = TextAlign.Center
        )
    }
}

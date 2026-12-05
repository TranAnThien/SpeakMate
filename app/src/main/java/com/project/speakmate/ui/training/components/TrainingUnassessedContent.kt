package com.project.speakmate.ui.training.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.ui.theme.DesignColor

@Composable
fun TrainingUnassessedContent(
    onStartPlacement: () -> Unit,
    onFreePractice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = DesignColor.Surface
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.training_your_path),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = DesignColor.Muted
                )
                Text(
                    text = stringResource(R.string.training_unassessed_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = DesignColor.Text
                )
                PathLevelBadge(level = null)
                Text(
                    text = stringResource(R.string.training_unassessed_description),
                    fontSize = 12.sp,
                    color = DesignColor.Muted
                )
                Button(
                    onClick = onStartPlacement,
                    modifier = Modifier.height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DesignColor.Primary,
                        contentColor = DesignColor.OnPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.training_start_placement),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
        PathFreePracticeCard(onClick = onFreePractice)
    }
}

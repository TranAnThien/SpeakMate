package com.project.speakmate.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.AppLanguage
import com.project.speakmate.ui.theme.DesignColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageScreen(
    selectedLanguage: AppLanguage,
    isLoading: Boolean,
    isSaving: Boolean,
    isSaveFailed: Boolean,
    hasLoadError: Boolean,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onRetrySave: () -> Unit = onRetry
) {
    val selectionEnabled = !isLoading && !isSaving && !hasLoadError

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.language_header),
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DesignColor.Text
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !isSaving
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.accessibility_back),
                            tint = DesignColor.Text
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DesignColor.Background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppLanguage.entries.forEach { language ->
                    val selected = !isLoading && selectedLanguage == language
                    val label =
                        stringResource(
                            if (language == AppLanguage.VIETNAMESE) R.string.settings_language_vietnamese
                            else R.string.settings_language_english
                        )
                    LanguageRadioCard(
                        label = label,
                        selected = selected,
                        enabled = selectionEnabled,
                        onClick = { onSelectLanguage(language) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.language_content_notice),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = DesignColor.Muted
            )

            when {
                isLoading -> {
                    LanguageStatusRow(message = stringResource(R.string.language_loading))
                }

                isSaving -> {
                    LanguageStatusRow(message = stringResource(R.string.language_saving))
                }

                hasLoadError -> {
                    Text(
                        text = stringResource(R.string.language_load_failed),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = DesignColor.Error
                    )
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, DesignColor.Outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DesignColor.Primary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.content_retry),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                isSaveFailed -> {
                    Text(
                        text = stringResource(R.string.language_save_failed),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = DesignColor.Error
                    )
                    Button(
                        onClick = onRetrySave,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DesignColor.Primary,
                            contentColor = DesignColor.OnPrimary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.content_retry),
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
private fun LanguageRadioCard(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick
                ),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                enabled = enabled,
                colors = RadioButtonDefaults.colors(
                    selectedColor = DesignColor.Primary,
                    unselectedColor = DesignColor.Muted
                )
            )
            Text(
                text = label,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = DesignColor.Text
            )
        }
    }
}

@Composable
private fun LanguageStatusRow(message: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.5.dp,
            color = DesignColor.Primary,
            trackColor = DesignColor.SurfaceContainerHigh
        )
        Text(
            text = message,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = DesignColor.Muted
        )
    }
}

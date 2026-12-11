package com.project.speakmate.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project.speakmate.R
import com.project.speakmate.domain.model.AppLanguage
import com.project.speakmate.ui.components.dialog.LegalDocumentDialog
import com.project.speakmate.ui.profile.components.SignOutConfirmationDialog
import com.project.speakmate.ui.profile.state.SettingsDialog
import com.project.speakmate.ui.profile.state.SettingsUiState
import com.project.speakmate.ui.theme.DesignColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onSelectLanguage: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onRequestSignOut: () -> Unit,
    onConfirmSignOut: () -> Unit,
    onCancelSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onDismissNotice: () -> Unit = {},
    onChangeLanguage: (AppLanguage) -> Unit = {},
    onBackFromLanguage: () -> Unit = {},
    onRetryLanguage: () -> Unit = {},
    onRetrySaveLanguage: () -> Unit = onRetryLanguage,
    onRetrySignOut: () -> Unit = {},
    languageLabel: String = ""
) {
    when (val dialog = state.activeDialog) {
        SettingsDialog.LanguageSelection -> {
            LanguageScreen(
                selectedLanguage = state.selectedLanguage,
                isLoading = state.isLanguageLoading,
                isSaving = state.isLanguageSaving,
                isSaveFailed = state.isLanguageSaveFailed,
                hasLoadError = state.hasLanguageLoadError,
                onBack = onBackFromLanguage,
                onSelectLanguage = onChangeLanguage,
                onRetry = onRetryLanguage,
                onRetrySave = onRetrySaveLanguage,
                modifier = modifier
            )
            return
        }
        SettingsDialog.SignOutConfirmation ->
            SignOutConfirmationDialog(
                onConfirmSignOut = onConfirmSignOut,
                onCancelSignOut = onCancelSignOut,
                pendingCompletionCount = state.pendingCompletionCount,
                previousPendingCompletionCount = state.previousPendingCompletionCount
            )
        is SettingsDialog.Notice -> LegalDocumentDialog(dialog.document, onDismissNotice)
        null -> Unit
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_header),
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DesignColor.Text
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !state.isSigningOut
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
        if (state.isSigningOut) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_signing_out_title),
                        fontSize = 24.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = DesignColor.Text,
                        textAlign = TextAlign.Center
                    )
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp),
                        color = DesignColor.Primary,
                        trackColor = DesignColor.SurfaceContainerHigh
                    )
                }
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsGroupLabel(text = stringResource(R.string.settings_application_heading))

                SettingsRowCard(
                    icon = Icons.Outlined.Language,
                    title = stringResource(R.string.settings_language),
                    trailingValue = languageLabel,
                    onClick = onSelectLanguage
                )
                SettingsRowCard(
                    icon = Icons.Outlined.Policy,
                    title = stringResource(R.string.settings_privacy_policy),
                    onClick = onOpenPrivacyPolicy
                )
                SettingsRowCard(
                    icon = Icons.Outlined.Description,
                    title = stringResource(R.string.auth_terms),
                    onClick = onOpenTerms
                )

                Spacer(modifier = Modifier.height(4.dp))
                SettingsGroupLabel(text = stringResource(R.string.settings_account_heading))

                if (!state.isSignOutFailed) {
                    SettingsRowCard(
                        icon = Icons.AutoMirrored.Outlined.ExitToApp,
                        title = stringResource(R.string.settings_sign_out),
                        isDestructive = true,
                        showChevron = true,
                        onClick = onRequestSignOut
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.settings_sign_out_failed_title),
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = DesignColor.Text
                        )
                        Text(
                            text = stringResource(R.string.settings_sign_out_failed_description),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = DesignColor.Text
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = onRetrySignOut,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp).height(48.dp),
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
private fun SettingsGroupLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        color = DesignColor.Muted
    )
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    trailingValue: String? = null,
    isDestructive: Boolean = false,
    showChevron: Boolean = true
) {
    val contentTint = if (isDestructive) DesignColor.Error else DesignColor.Text

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = DesignColor.Surface
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDestructive) DesignColor.Error else DesignColor.Muted
            )
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = contentTint
            )
            if (!trailingValue.isNullOrBlank()) {
                Text(
                    text = trailingValue,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = DesignColor.Muted
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = DesignColor.Muted
                )
            }
        }
    }
}

package com.project.speakmate.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.auth.state.GoogleSignInStatus
import com.project.speakmate.ui.auth.state.GoogleSignInUiState
import com.project.speakmate.ui.components.dialog.LegalDocumentDialog
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.components.text.BodyText
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.components.text.HeadingText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.theme.DesignTypography

@Composable
fun GoogleSignInScreen(
    state: GoogleSignInUiState,
    onSignIn: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onRetryProfile: () -> Unit,
    onSignOut: () -> Unit,
    onDismissLegalInformation: () -> Unit,
    modifier: Modifier = Modifier,
    onDismissCancelledNotice: () -> Unit = {}
) {
    val legalDocument = state.legalDocument
    if (legalDocument != null) {
        LegalDocumentDialog(legalDocument, onDismissLegalInformation)
    }
    if (state.isCheckingProfile) {
        StartupLoadingContent(
            title = stringResource(R.string.auth_profile_loading_title),
            body = stringResource(R.string.auth_profile_loading_description),
            modifier = modifier
        )
        return
    }
    if (state.status == GoogleSignInStatus.PROFILE_ERROR ||
        (state.userId != null && state.status == GoogleSignInStatus.SIGNING_OUT)) {
        ProfileGateErrorContent(
            isSigningOut = state.status == GoogleSignInStatus.SIGNING_OUT,
            onRetry = onRetryProfile,
            onSignOut = onSignOut,
            modifier = modifier
        )
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val cancelledMessage = stringResource(R.string.auth_cancelled)
    LaunchedEffect(state.status, cancelledMessage) {
        if (state.status == GoogleSignInStatus.CANCELLED) {
            snackbarHostState.showSnackbar(cancelledMessage)
            onDismissCancelledNotice()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DesignColor.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(4.dp),
                    containerColor = DesignColor.Text,
                    contentColor = DesignColor.Surface
                ) {
                    Text(
                        text = data.visuals.message,
                        style = DesignTypography.Detail.copy(color = DesignColor.Surface)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val contentHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = contentHeight)
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_auth_logo),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.size(160.dp).clip(RoundedCornerShape(32.dp))
                    )
                    Column(
                        modifier = Modifier.widthIn(max = 320.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeadingText(
                            text = stringResource(R.string.app_name),
                            style = DesignTypography.SectionTitle,
                            textAlign = TextAlign.Center
                        )
                        DetailText(
                            text = stringResource(R.string.auth_tagline),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val errorMessage =
                    when (state.status) {
                        GoogleSignInStatus.ERROR -> stringResource(R.string.auth_sign_in_error)
                        GoogleSignInStatus.OFFLINE -> stringResource(R.string.auth_offline)
                        else -> null
                    }
                if (errorMessage != null) {
                    DetailText(
                        text = errorMessage,
                        modifier = Modifier.fillMaxWidth(),
                        color = DesignColor.Error,
                        textAlign = TextAlign.Center
                    )
                }

                GoogleSignInButton(state.status, onSignIn)

                TextButton(
                    onClick = onOpenTerms,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(contentColor = DesignColor.Primary)
                ) {
                    Text(
                        text = stringResource(R.string.auth_terms),
                        style = DesignTypography.Button,
                        textAlign = TextAlign.Center
                    )
                }

                TextButton(
                    onClick = onOpenPrivacyPolicy,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(contentColor = DesignColor.Primary)
                ) {
                    Text(
                        text = stringResource(R.string.auth_privacy_policy),
                        style = DesignTypography.Button,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleSignInButton(status: GoogleSignInStatus, onSignIn: () -> Unit) {
    val isLoading = status == GoogleSignInStatus.LOADING || status == GoogleSignInStatus.SIGNING_OUT
    OutlinedButton(
        onClick = onSignIn,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        enabled = !isLoading,
        shape = CircleShape,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLoading) DesignColor.OutlineSubtle else DesignColor.Outline
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = DesignColor.Primary,
            disabledContentColor = DesignColor.Primary
        ),
        contentPadding = PaddingValues(start = if (isLoading) 24.dp else 16.dp, end = 24.dp)
    ) {
        if (isLoading) {
            SpeakMateLoadingIndicator(size = 20.dp, strokeWidth = 2.dp)
        } else {
            Image(
                painter = painterResource(R.drawable.ic_auth_google),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text =
                stringResource(
                    when (status) {
                        GoogleSignInStatus.LOADING -> R.string.auth_signing_in
                        GoogleSignInStatus.SIGNING_OUT -> R.string.auth_signing_out
                        GoogleSignInStatus.ERROR,
                        GoogleSignInStatus.OFFLINE -> R.string.content_retry
                        else -> R.string.auth_continue_with_google
                    }
                ),
            style = DesignTypography.Button,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StartupLoadingContent(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        SpeakMateLoadingIndicator(size = 48.dp, strokeWidth = 4.dp)
        Column(
            modifier = Modifier.widthIn(max = 332.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HeadingText(
                text = title,
                style = DesignTypography.SectionTitle,
                textAlign = TextAlign.Center
            )
            BodyText(
                text = body,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ProfileGateErrorContent(
    isSigningOut: Boolean,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
            .padding(horizontal = 16.dp)
    ) {
        HeadingText(
            text = stringResource(R.string.auth_profile_header),
            style = DesignTypography.PageTitle,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_auth_profile_error),
                    contentDescription = null,
                    modifier = Modifier.size(192.dp).clip(RoundedCornerShape(24.dp))
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HeadingText(
                        text = stringResource(R.string.auth_profile_error_title),
                        style = DesignTypography.SectionTitle,
                        textAlign = TextAlign.Center
                    )
                    BodyText(
                        text = stringResource(R.string.auth_profile_error_description),
                        textAlign = TextAlign.Center
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = onRetry,
                        enabled = !isSigningOut,
                        modifier = Modifier
                            .width(212.dp)
                            .height(48.dp)
                            .alpha(if (isSigningOut) 0.5f else 1f),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DesignColor.Primary,
                            contentColor = DesignColor.OnPrimary,
                            disabledContainerColor = DesignColor.Primary,
                            disabledContentColor = DesignColor.OnPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.content_retry),
                            style = DesignTypography.Button
                        )
                    }
                    if (isSigningOut) {
                        Surface(
                            modifier = Modifier.width(212.dp).height(48.dp),
                            shape = CircleShape,
                            color = DesignColor.PrimaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                SpeakMateLoadingIndicator(
                                    size = 20.dp,
                                    strokeWidth = 2.dp,
                                    color = DesignColor.OnPrimaryContainer
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.auth_signing_out),
                                    style = DesignTypography.Button.copy(color = DesignColor.OnPrimaryContainer)
                                )
                            }
                        }
                    } else {
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.width(212.dp).height(48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = DesignColor.Primary
                            ),
                            contentPadding = PaddingValues(horizontal = 24.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_sign_out),
                                style = DesignTypography.Button
                            )
                        }
                    }
                }
            }
        }
    }
}

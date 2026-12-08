package id.dompetku.dompetku.feature.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.amberHeaderGlow
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.ui.ErrorBanner
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.PrimaryButton
import id.dompetku.dompetku.core.ui.SecondaryPillButton
import id.dompetku.dompetku.core.util.PhoneUtils

@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onPhoneDigitsChanged: (String) -> Unit,
    onSendOtpClick: (Activity) -> Unit,
    onGoogleSignInClick: (Context) -> Unit,
    onRetrySetupClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var isPhoneFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .amberHeaderGlow(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DompetkuDimens.ScreenPaddingH),
        ) {
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXl))

            // Brand header (senada dengan referensi: hangat, bersih, ikon flat-stroke tebal)
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(DompetkuRadii.CardLarge)
                    .background(DompetkuColors.AmberSurfaceSoft)
                    .border(
                        width = DompetkuDimens.BorderWidthFocus,
                        color = DompetkuColors.IconStroke,
                        shape = DompetkuRadii.CardLarge,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_dompetku_logo),
                    contentDescription = stringResource(R.string.cd_dompetku_logo),
                    modifier = Modifier.size(38.dp),
                )
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

            Text(
                text = stringResource(R.string.auth_login_title),
                style = DompetkuTextStyles.AuthTitle,
                color = DompetkuColors.TextHeading,
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))

            Text(
                text = stringResource(R.string.auth_login_subtitle),
                style = DompetkuTextStyles.InputBody.copy(fontWeight = FontWeight.Normal),
                color = DompetkuColors.TextMuted,
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SectionGap))

            if (uiState.isSettingUpProfile) {
                LoadingStateSkeleton()
            } else {
                // Kartu Masuk Nomor HP
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .softCardShadow(shape = DompetkuRadii.CardLarge)
                        .clip(DompetkuRadii.CardLarge)
                        .background(DompetkuColors.Surface)
                        .padding(DompetkuDimens.SpaceLg),
                ) {
                    Text(
                        text = stringResource(R.string.auth_phone_label),
                        style = DompetkuTextStyles.CardHeader,
                        color = DompetkuColors.TextPrimary,
                    )

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))

                    val borderColor = when {
                        uiState.phoneErrorRes != null -> DompetkuColors.Expense
                        isPhoneFocused -> DompetkuColors.Primary
                        else -> DompetkuColors.SurfaceInput
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = DompetkuDimens.InputHeight)
                            .clip(DompetkuRadii.InputField)
                            .background(
                                if (isPhoneFocused) DompetkuColors.Surface else DompetkuColors.SurfaceInput,
                            )
                            .border(
                                width = DompetkuDimens.BorderWidthFocus,
                                color = borderColor,
                                shape = DompetkuRadii.InputField,
                            )
                            .padding(horizontal = DompetkuDimens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(DompetkuRadii.Pill)
                                .background(DompetkuColors.AmberSurfaceSoft)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.auth_phone_prefix),
                                style = DompetkuTextStyles.PillLabel,
                                color = DompetkuColors.OnPrimaryDark,
                            )
                        }

                        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))

                        BasicTextField(
                            value = uiState.phoneDigits,
                            onValueChange = onPhoneDigitsChanged,
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { isPhoneFocused = it.isFocused },
                            enabled = !uiState.isBusy,
                            singleLine = true,
                            textStyle = DompetkuTextStyles.InputBody.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = DompetkuColors.TextHeading,
                                fontFeatureSettings = "tnum",
                            ),
                            cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (activity != null) onSendOtpClick(activity)
                                },
                            ),
                            visualTransformation = remember { IndonesianPhoneVisualTransformation() },
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (uiState.phoneDigits.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.auth_phone_placeholder),
                                            style = DompetkuTextStyles.InputBody,
                                            color = DompetkuColors.TextSecondary,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))

                    val helperText = uiState.phoneErrorRes?.let { stringResource(it) }
                        ?: stringResource(R.string.auth_phone_helper)
                    Text(
                        text = helperText,
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = if (uiState.phoneErrorRes != null) {
                            DompetkuColors.Expense
                        } else {
                            DompetkuColors.TextSecondary
                        },
                    )

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

                    PrimaryButton(
                        text = stringResource(R.string.auth_btn_send_otp),
                        onClick = {
                            if (activity != null) onSendOtpClick(activity)
                        },
                        enabled = uiState.canSubmitPhone,
                        loading = uiState.isLoadingPhone,
                    )
                }

                // Error Banner global (dengan animasi muncul halus)
                AnimatedVisibility(
                    visible = uiState.errorMessageRes != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    uiState.errorMessageRes?.let { errorRes ->
                        Column {
                            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
                            ErrorBanner(message = stringResource(errorRes))
                            if (errorRes == R.string.auth_error_setup_profile) {
                                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                                PrimaryButton(
                                    text = stringResource(R.string.action_retry),
                                    onClick = onRetrySetupClick,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

                // Pemisah "atau"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceSm),
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = DompetkuColors.Divider,
                    )
                    Text(
                        text = stringResource(R.string.auth_divider_or),
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = DompetkuColors.TextSecondary,
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = DompetkuColors.Divider,
                    )
                }

                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

                // Tombol Google Sign-In
                SecondaryPillButton(
                    text = stringResource(R.string.auth_btn_google),
                    onClick = { onGoogleSignInClick(activity ?: context) },
                    enabled = !uiState.isBusy,
                    loading = uiState.isLoadingGoogle,
                    leadingIcon = {
                        Image(
                            painter = painterResource(id = R.drawable.ic_google_logo),
                            contentDescription = stringResource(R.string.cd_google_logo),
                            modifier = Modifier.size(20.dp),
                        )
                    },
                )
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXl))

            // Catatan Keamanan Bawah
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = DompetkuDimens.SpaceLg),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_security_lock),
                    contentDescription = stringResource(R.string.cd_security_lock),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
                Text(
                    text = stringResource(R.string.auth_security_note),
                    style = DompetkuTextStyles.PocketSubtitle,
                    color = DompetkuColors.TextSecondary,
                    textAlign = TextAlign.Start,
                )
            }
        }
    }
}

private class IndonesianPhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val formatted = PhoneUtils.formatLocalForDisplay(text.text)
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, text.text.length)
                var hyphensBefore = 0
                if (clamped > 3) hyphensBefore++
                if (clamped > 7) hyphensBefore++
                if (clamped > 11) hyphensBefore++
                return (clamped + hyphensBefore).coerceAtMost(formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                val hyphensBefore = formatted.take(clamped).count { it == '-' }
                return (clamped - hyphensBefore).coerceIn(0, text.text.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun LoginScreenPreview320() {
    DompetkuTheme {
        LoginScreen(
            uiState = AuthUiState(phoneDigits = "81234567890"),
            onPhoneDigitsChanged = {},
            onSendOtpClick = {},
            onGoogleSignInClick = {},
            onRetrySetupClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun LoginScreenPreview360() {
    DompetkuTheme {
        LoginScreen(
            uiState = AuthUiState(),
            onPhoneDigitsChanged = {},
            onSendOtpClick = {},
            onGoogleSignInClick = {},
            onRetrySetupClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun LoginScreenPreview412ErrorLargeFont() {
    DompetkuTheme {
        LoginScreen(
            uiState = AuthUiState(
                phoneDigits = "8123",
                phoneErrorRes = R.string.auth_error_phone_invalid,
                errorMessageRes = R.string.auth_error_network,
            ),
            onPhoneDigitsChanged = {},
            onSendOtpClick = {},
            onGoogleSignInClick = {},
            onRetrySetupClick = {},
        )
    }
}

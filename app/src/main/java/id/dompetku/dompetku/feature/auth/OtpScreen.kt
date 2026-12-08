package id.dompetku.dompetku.feature.auth

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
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
import id.dompetku.dompetku.core.util.PhoneUtils
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OtpScreen(
    uiState: AuthUiState,
    onOtpChanged: (String) -> Unit,
    onConfirmOtpClick: () -> Unit,
    onResendOtpClick: (Activity) -> Unit,
    onRetrySetupClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    val shakeOffset = remember { Animatable(0f) }
    val cursorTransition = rememberInfiniteTransition(label = "otp_cursor_blink")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "otp_cursor_alpha",
    )
    val isProfileSetupFailed = uiState.errorMessageRes == R.string.auth_error_setup_profile

    BackHandler(enabled = !uiState.isBusy) {
        onBackClick()
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(uiState.otpShakeTrigger) {
        if (uiState.otpShakeTrigger > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val offsets = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 48),
                )
            }
        }
    }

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
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            // Tombol kembali bulat putih berbayangan lembut
            Box(
                modifier = Modifier
                    .size(DompetkuDimens.IconButtonTouchTarget)
                    .softCardShadow(shape = DompetkuRadii.Pill)
                    .clip(DompetkuRadii.Pill)
                    .background(DompetkuColors.Surface)
                    .clickable(enabled = !uiState.isBusy, onClick = onBackClick),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.cd_back),
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

            Text(
                text = stringResource(R.string.auth_otp_title),
                style = DompetkuTextStyles.AuthTitle,
                color = DompetkuColors.TextHeading,
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))

            val maskedPhone = PhoneUtils.maskE164(uiState.e164Phone)
            Text(
                text = stringResource(R.string.auth_otp_subtitle, maskedPhone),
                style = DompetkuTextStyles.InputBody.copy(fontWeight = FontWeight.Normal),
                color = DompetkuColors.TextMuted,
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))

            Text(
                text = stringResource(R.string.auth_otp_change_number),
                style = DompetkuTextStyles.ActionLink,
                color = DompetkuColors.TextPrimary,
                modifier = Modifier
                    .clickable(enabled = !uiState.isBusy, onClick = onBackClick)
                    .drawBehind {
                        val strokePx = 2.dp.toPx()
                        val y = size.height + 2.dp.toPx()
                        drawLine(
                            color = DompetkuColors.Primary,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = strokePx,
                        )
                    }
                    .padding(vertical = 2.dp),
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SectionGap))

            if (uiState.isSettingUpProfile) {
                LoadingStateSkeleton()
            } else {
                // 6 Kotak Digit OTP (responsif, mendukung ketik & paste sekaligus)
                BasicTextField(
                    value = uiState.otpCode,
                    onValueChange = onOtpChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    enabled = !uiState.isBusy && !isProfileSetupFailed,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onConfirmOtpClick() },
                    ),
                    decorationBox = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                        ) {
                            repeat(AuthUiState.OTP_LENGTH) { index ->
                                val digit = uiState.otpCode.getOrNull(index)?.toString() ?: ""
                                val isCurrent = index == uiState.otpCode.length.coerceAtMost(AuthUiState.OTP_LENGTH - 1) &&
                                    uiState.otpCode.length < AuthUiState.OTP_LENGTH
                                val hasError = uiState.errorMessageRes != null

                                val boxBackground = when {
                                    hasError -> DompetkuColors.ExpenseContainer
                                    digit.isNotEmpty() || isCurrent -> DompetkuColors.Surface
                                    else -> DompetkuColors.SurfaceInput
                                }
                                val boxBorderColor = when {
                                    hasError -> DompetkuColors.Expense
                                    isCurrent -> DompetkuColors.Primary
                                    digit.isNotEmpty() -> DompetkuColors.TextPrimary
                                    else -> DompetkuColors.SurfaceInput
                                }
                                val boxBorderWidth = if (isCurrent) {
                                    DompetkuDimens.BorderWidthStrong
                                } else {
                                    DompetkuDimens.BorderWidthFocus
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 54.dp)
                                        .clip(DompetkuRadii.InputField)
                                        .background(boxBackground)
                                        .border(
                                            width = boxBorderWidth,
                                            color = boxBorderColor,
                                            shape = DompetkuRadii.InputField,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (digit.isEmpty() && isCurrent && !isProfileSetupFailed && !uiState.isBusy) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .height(22.dp)
                                                .alpha(cursorAlpha)
                                                .background(DompetkuColors.PrimaryVibrant),
                                        )
                                    } else {
                                        Text(
                                            text = digit,
                                            style = DompetkuTextStyles.OtpDigit,
                                            color = if (hasError) {
                                                DompetkuColors.Expense
                                            } else {
                                                DompetkuColors.TextHeading
                                            },
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    },
                )

                AnimatedVisibility(
                    visible = uiState.errorMessageRes != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    uiState.errorMessageRes?.let { errorRes ->
                        Column {
                            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
                            ErrorBanner(message = stringResource(errorRes))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(DompetkuDimens.SectionGap))

                if (isProfileSetupFailed) {
                    PrimaryButton(
                        text = stringResource(R.string.action_retry),
                        onClick = onRetrySetupClick,
                        enabled = !uiState.isBusy,
                        loading = uiState.isSettingUpProfile,
                    )
                } else {
                    PrimaryButton(
                        text = if (uiState.isVerifyingOtp) {
                            stringResource(R.string.auth_otp_loading)
                        } else {
                            stringResource(R.string.auth_otp_verify_btn)
                        },
                        onClick = onConfirmOtpClick,
                        enabled = uiState.canSubmitOtp,
                        loading = uiState.isVerifyingOtp,
                    )
                }

                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

                // Timer / Tombol Kirim Ulang
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (uiState.resendSecondsRemaining > 0) {
                        val minutes = uiState.resendSecondsRemaining / 60
                        val seconds = uiState.resendSecondsRemaining % 60
                        val formattedTimer = String.format(Locale.US, "%02d:%02d", minutes, seconds)
                        Box(
                            modifier = Modifier
                                .clip(DompetkuRadii.Pill)
                                .background(DompetkuColors.SurfaceInput)
                                .padding(
                                    horizontal = DompetkuDimens.SpaceMd,
                                    vertical = DompetkuDimens.SpaceXs,
                                ),
                        ) {
                            Text(
                                text = stringResource(R.string.auth_otp_resend_countdown, formattedTimer),
                                style = DompetkuTextStyles.PocketSubtitle,
                                color = DompetkuColors.TextSecondary,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.auth_otp_resend_btn),
                            style = DompetkuTextStyles.ActionLink,
                            color = if (uiState.canResendOtp) {
                                DompetkuColors.TextPrimary
                            } else {
                                DompetkuColors.TextSecondary
                            },
                            modifier = Modifier
                                .clickable(
                                    enabled = uiState.canResendOtp && activity != null,
                                    onClick = {
                                        if (activity != null) onResendOtpClick(activity)
                                    },
                                )
                                .drawBehind {
                                    val strokePx = 2.dp.toPx()
                                    val y = size.height + 2.dp.toPx()
                                    drawLine(
                                        color = DompetkuColors.Primary,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = strokePx,
                                    )
                                }
                                .padding(vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXl))
        }
    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun OtpScreenPreview320() {
    DompetkuTheme {
        OtpScreen(
            uiState = AuthUiState(
                e164Phone = "+6281234567890",
                otpCode = "123",
                resendSecondsRemaining = 45,
            ),
            onOtpChanged = {},
            onConfirmOtpClick = {},
            onResendOtpClick = {},
            onRetrySetupClick = {},
            onBackClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun OtpScreenPreview360() {
    DompetkuTheme {
        OtpScreen(
            uiState = AuthUiState(
                e164Phone = "+6281234567890",
                otpCode = "123456",
                resendSecondsRemaining = 0,
            ),
            onOtpChanged = {},
            onConfirmOtpClick = {},
            onResendOtpClick = {},
            onRetrySetupClick = {},
            onBackClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun OtpScreenPreview412ErrorLargeFont() {
    DompetkuTheme {
        OtpScreen(
            uiState = AuthUiState(
                e164Phone = "+6281234567890",
                otpCode = "999999",
                errorMessageRes = R.string.auth_error_otp_invalid,
                resendSecondsRemaining = 12,
            ),
            onOtpChanged = {},
            onConfirmOtpClick = {},
            onResendOtpClick = {},
            onRetrySetupClick = {},
            onBackClick = {},
        )
    }
}

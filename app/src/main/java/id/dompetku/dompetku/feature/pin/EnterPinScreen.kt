package id.dompetku.dompetku.feature.pin

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.security.PinManager
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.amberHeaderGlow
import id.dompetku.dompetku.core.ui.ErrorBanner
import id.dompetku.dompetku.core.ui.PinDotsIndicator
import id.dompetku.dompetku.core.ui.PinPad
import java.util.Locale

@Composable
fun EnterPinScreen(
    uiState: PinUiState,
    onDigitClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
    onForgotPinClick: () -> Unit,
    onDismissForgotPin: () -> Unit,
    onConfirmForgotPin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Kunci layar tidak boleh bisa dilewati dengan tombol Back sistem.
    BackHandler(enabled = true) { }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .amberHeaderGlow(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .padding(horizontal = DompetkuDimens.ScreenPaddingH),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXxl))

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(DompetkuRadii.CardLarge)
                    .background(DompetkuColors.AmberSurfaceSoft),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_security_lock),
                    contentDescription = stringResource(R.string.cd_security_lock),
                    modifier = Modifier.size(40.dp),
                )
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            Text(
                text = stringResource(R.string.pin_enter_title),
                style = DompetkuTextStyles.PinTitle,
                color = DompetkuColors.TextHeading,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))

            Text(
                text = stringResource(R.string.pin_enter_subtitle),
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextMuted,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXl))

            PinDotsIndicator(
                enteredLength = uiState.enterPinInput.length,
                isError = uiState.enterErrorRes != null || uiState.isLockedOut,
                shakeTrigger = uiState.enterShakeTrigger,
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            if (uiState.isVerifyingPin) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = DompetkuColors.Primary,
                    )
                    Text(
                        text = stringResource(R.string.pin_enter_verifying),
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = DompetkuColors.TextMuted,
                    )
                }
            }

            // Kartu hitung mundur 30 detik setelah 3x salah
            AnimatedVisibility(
                visible = uiState.isLockedOut,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                LockoutCountdownCard(
                    secondsRemaining = uiState.lockoutSecondsRemaining,
                )
            }

            // Banner sisa percobaan atau peringatan percobaan terakhir
            AnimatedVisibility(
                visible = !uiState.isLockedOut && uiState.enterErrorRes != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                uiState.enterErrorRes?.let { errorRes ->
                    val message = if (uiState.enterErrorFormatArg != null) {
                        stringResource(errorRes, uiState.enterErrorFormatArg)
                    } else {
                        stringResource(errorRes)
                    }
                    ErrorBanner(message = message)
                }
            }

                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

                    PinPad(
                        onDigitClick = onDigitClick,
                        onBackspaceClick = onBackspaceClick,
                        enabled = !uiState.isVerifyingPin && !uiState.isSigningOut && !uiState.isLockedOut,
                        backspaceEnabled = uiState.enterPinInput.isNotEmpty(),
                        leftActionLabel = stringResource(R.string.pin_forgot_btn),
                        onLeftActionClick = onForgotPinClick,
                    )

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
                }
            }
        }
    }

    if (uiState.showForgotPinDialog) {
        AlertDialog(
            onDismissRequest = onDismissForgotPin,
            containerColor = DompetkuColors.Surface,
            titleContentColor = DompetkuColors.TextHeading,
            textContentColor = DompetkuColors.TextMuted,
            title = {
                Text(
                    text = stringResource(R.string.pin_forgot_dialog_title),
                    style = DompetkuTextStyles.SectionTitle,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.pin_forgot_dialog_body),
                    style = DompetkuTextStyles.PocketSubtitle,
                )
            },
            dismissButton = {
                TextButton(onClick = onDismissForgotPin) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = DompetkuTextStyles.ActionLink,
                        color = DompetkuColors.TextMuted,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmForgotPin) {
                    Text(
                        text = stringResource(R.string.pin_forgot_dialog_confirm),
                        style = DompetkuTextStyles.ActionLink,
                        color = DompetkuColors.Expense,
                    )
                }
            },
        )
    }
}

@Composable
private fun LockoutCountdownCard(
    secondsRemaining: Int,
) {
    val totalSeconds = (PinManager.LOCKOUT_DURATION_MS / 1000L).toFloat().coerceAtLeast(1f)
    val animatedProgress by animateFloatAsState(
        targetValue = (secondsRemaining / totalSeconds).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "lockout_progress",
    )
    val formatted = String.format(Locale.US, "00:%02d", secondsRemaining.coerceAtLeast(0))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.ExpenseContainer)
            .padding(DompetkuDimens.SpaceMd),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.pin_enter_lockout_title),
            style = DompetkuTextStyles.PillLabel,
            color = DompetkuColors.Expense,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXxs))
        Text(
            text = stringResource(R.string.pin_enter_lockout_countdown, formatted),
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(DompetkuRadii.Pill),
            color = DompetkuColors.Primary,
            trackColor = DompetkuColors.Surface,
        )
    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun EnterPinScreenPreview320() {
    DompetkuTheme {
        EnterPinScreen(
            uiState = PinUiState(
                enterPinInput = "12",
                failCount = 1,
                remainingAttempts = 4,
                enterErrorRes = R.string.pin_enter_wrong_remaining,
                enterErrorFormatArg = 4,
            ),
            onDigitClick = {},
            onBackspaceClick = {},
            onForgotPinClick = {},
            onDismissForgotPin = {},
            onConfirmForgotPin = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun EnterPinScreenPreview360Lockout() {
    DompetkuTheme {
        EnterPinScreen(
            uiState = PinUiState(
                failCount = 3,
                remainingAttempts = 2,
                lockoutSecondsRemaining = 24,
            ),
            onDigitClick = {},
            onBackspaceClick = {},
            onForgotPinClick = {},
            onDismissForgotPin = {},
            onConfirmForgotPin = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun EnterPinScreenPreview412LastAttemptLargeFont() {
    DompetkuTheme {
        EnterPinScreen(
            uiState = PinUiState(
                enterPinInput = "1234",
                failCount = 4,
                remainingAttempts = 1,
                enterErrorRes = R.string.pin_enter_last_attempt_warning,
            ),
            onDigitClick = {},
            onBackspaceClick = {},
            onForgotPinClick = {},
            onDismissForgotPin = {},
            onConfirmForgotPin = {},
        )
    }
}

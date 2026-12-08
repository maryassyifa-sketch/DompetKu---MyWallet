package id.dompetku.dompetku.feature.pin

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import id.dompetku.dompetku.core.ui.PinDotsIndicator
import id.dompetku.dompetku.core.ui.PinPad

@Composable
fun CreatePinScreen(
    uiState: PinUiState,
    onDigitClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
    onBackToStepOne: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Di langkah 2 tombol back kembali ke langkah 1; di langkah 1 cegah bypass buat PIN.
    BackHandler(enabled = true) {
        if (uiState.createStep == CreatePinStep.CONFIRM_NEW && !uiState.isSavingPin) {
            onBackToStepOne()
        }
    }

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
                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            // Bar atas: tombol kembali (hanya di langkah 2) + pil indikator langkah
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DompetkuDimens.IconButtonTouchTarget),
            ) {
                if (uiState.createStep == CreatePinStep.CONFIRM_NEW) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(DompetkuDimens.IconButtonTouchTarget)
                            .softCardShadow(shape = DompetkuRadii.Pill)
                            .clip(DompetkuRadii.Pill)
                            .background(DompetkuColors.Surface)
                            .clickable(
                                enabled = !uiState.isSavingPin,
                                onClick = onBackToStepOne,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.cd_back),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(DompetkuRadii.Pill)
                        .background(DompetkuColors.AmberSurfaceSoft)
                        .padding(
                            horizontal = DompetkuDimens.SpaceMd,
                            vertical = 6.dp,
                        ),
                ) {
                    Text(
                        text = if (uiState.createStep == CreatePinStep.ENTER_NEW) {
                            stringResource(R.string.pin_step_1)
                        } else {
                            stringResource(R.string.pin_step_2)
                        },
                        style = DompetkuTextStyles.PillLabel,
                        color = DompetkuColors.OnPrimaryDark,
                    )
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

            // Ikon gembok flat-stroke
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

            AnimatedContent(
                targetState = uiState.createStep,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "create_pin_header_step",
            ) { step ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (step == CreatePinStep.ENTER_NEW) {
                            stringResource(R.string.pin_create_title)
                        } else {
                            stringResource(R.string.pin_confirm_title)
                        },
                        style = DompetkuTextStyles.PinTitle,
                        color = DompetkuColors.TextHeading,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                    Text(
                        text = if (step == CreatePinStep.ENTER_NEW) {
                            stringResource(R.string.pin_create_subtitle)
                        } else {
                            stringResource(R.string.pin_confirm_subtitle)
                        },
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = DompetkuColors.TextMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (uiState.showCorruptedNotice) {
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DompetkuRadii.CardSmall)
                        .background(DompetkuColors.AmberSurfaceSoft)
                        .padding(
                            horizontal = DompetkuDimens.SpaceMd,
                            vertical = DompetkuDimens.SpaceXs,
                        ),
                ) {
                    Text(
                        text = stringResource(R.string.pin_enter_corrupted_reset),
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = DompetkuColors.OnPrimaryDark,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXl))

            // 6 Titik PIN dengan animasi pop & shake
            PinDotsIndicator(
                enteredLength = uiState.createPinInput.length,
                isError = uiState.createErrorRes != null,
                shakeTrigger = uiState.createShakeTrigger,
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            if (uiState.isSavingPin) {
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
                        text = stringResource(R.string.pin_create_saving),
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = DompetkuColors.TextMuted,
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.createErrorRes != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                uiState.createErrorRes?.let { errorRes ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ErrorBanner(message = stringResource(errorRes))
                        if (uiState.createStep == CreatePinStep.CONFIRM_NEW) {
                            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                            Text(
                                text = stringResource(R.string.pin_create_restart),
                                style = DompetkuTextStyles.ActionLink,
                                color = DompetkuColors.TextPrimary,
                                modifier = Modifier
                                    .clickable(
                                        enabled = !uiState.isSavingPin,
                                        onClick = onBackToStepOne,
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
                        enabled = !uiState.isSavingPin,
                        backspaceEnabled = uiState.createPinInput.isNotEmpty(),
                    )

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun CreatePinScreenPreview320() {
    DompetkuTheme {
        CreatePinScreen(
            uiState = PinUiState(
                createStep = CreatePinStep.ENTER_NEW,
                createPinInput = "123",
            ),
            onDigitClick = {},
            onBackspaceClick = {},
            onBackToStepOne = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun CreatePinScreenPreview360() {
    DompetkuTheme {
        CreatePinScreen(
            uiState = PinUiState(
                createStep = CreatePinStep.CONFIRM_NEW,
                createPinInput = "12",
                createErrorRes = R.string.pin_create_mismatch,
            ),
            onDigitClick = {},
            onBackspaceClick = {},
            onBackToStepOne = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun CreatePinScreenPreview412LargeFont() {
    DompetkuTheme {
        CreatePinScreen(
            uiState = PinUiState(
                createStep = CreatePinStep.CONFIRM_NEW,
                createPinInput = "123456",
                isSavingPin = true,
            ),
            onDigitClick = {},
            onBackspaceClick = {},
            onBackToStepOne = {},
        )
    }
}

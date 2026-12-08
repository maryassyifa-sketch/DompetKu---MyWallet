package id.dompetku.dompetku.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.security.PinManager
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import kotlin.math.roundToInt

/**
 * 6 titik indikator PIN dengan animasi pop pegas tiap digit masuk dan getar horizontal
 * (shake 3 siklus teredam) serta warna merah saat PIN salah (docs/USULAN_UI.md bagian 2.3 & 3).
 */
@Composable
fun PinDotsIndicator(
    enteredLength: Int,
    modifier: Modifier = Modifier,
    pinLength: Int = PinManager.PIN_LENGTH,
    isError: Boolean = false,
    shakeTrigger: Int = 0,
) {
    val haptic = LocalHapticFeedback.current
    val shakeOffsetX = remember { Animatable(0f) }
    var isShakingError by remember { mutableStateOf(false) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            isShakingError = true
            try {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val keyframes = listOf(-18f, 18f, -14f, 14f, -8f, 8f, -3f, 0f)
                keyframes.forEach { target ->
                    shakeOffsetX.animateTo(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 45),
                    )
                }
            } finally {
                shakeOffsetX.snapTo(0f)
                isShakingError = false
            }
        }
    }

    val flashAllRed = isShakingError && enteredLength == 0

    Row(
        modifier = modifier.offset { IntOffset(shakeOffsetX.value.roundToInt(), 0) },
        horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.PinDotSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pinLength) { index ->
            val isFilled = index < enteredLength
            PinDot(
                filled = isFilled,
                isErrorOutline = isError,
                flashSolidError = flashAllRed,
            )
        }
    }
}

@Composable
private fun PinDot(
    filled: Boolean,
    isErrorOutline: Boolean,
    flashSolidError: Boolean,
) {
    val popScale = remember { Animatable(1f) }

    LaunchedEffect(filled) {
        if (filled) {
            popScale.snapTo(0.65f)
            popScale.animateTo(
                targetValue = 1.2f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        } else {
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 120),
            )
        }
    }

    val fillColor by animateColorAsState(
        targetValue = when {
            flashSolidError -> DompetkuColors.Expense
            filled -> DompetkuColors.Primary
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 140),
        label = "pin_dot_fill",
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            flashSolidError -> DompetkuColors.Expense
            filled -> DompetkuColors.TextPrimary
            isErrorOutline -> DompetkuColors.Expense
            else -> DompetkuColors.IconInactiveFill
        },
        animationSpec = tween(durationMillis = 140),
        label = "pin_dot_border",
    )

    Box(
        modifier = Modifier
            .size(DompetkuDimens.PinDotSize)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .clip(CircleShape)
            .background(fillColor)
            .border(
                width = DompetkuDimens.BorderWidthFocus,
                color = borderColor,
                shape = CircleShape,
            ),
    )
}

/**
 * Keypad numerik 3x4 custom untuk CreatePinScreen, EnterPinScreen, dan ChangePinScreen.
 * Responsif untuk lebar 320-420 dp dan skala font hingga 1.3x.
 */
@Composable
fun PinPad(
    onDigitClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backspaceEnabled: Boolean = true,
    leftActionLabel: String? = null,
    onLeftActionClick: (() -> Unit)? = null,
) {
    val rows = remember {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f),
        verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
    ) {
        rows.forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
            ) {
                rowDigits.forEach { digit ->
                    PinDigitKey(
                        digit = digit,
                        enabled = enabled,
                        onClick = { onDigitClick(digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Baris 4: [aksi kiri / kosong] - [0] - [backspace]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = DompetkuDimens.PinKeyMinHeight),
                contentAlignment = Alignment.Center,
            ) {
                if (leftActionLabel != null && onLeftActionClick != null) {
                    Text(
                        text = leftActionLabel,
                        style = DompetkuTextStyles.PillLabel,
                        color = DompetkuColors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .clip(DompetkuRadii.Pill)
                            .clickable(
                                role = Role.Button,
                                onClick = onLeftActionClick,
                            )
                            .padding(
                                horizontal = DompetkuDimens.SpaceXs,
                                vertical = DompetkuDimens.SpaceXs,
                            ),
                    )
                }
            }

            PinDigitKey(
                digit = "0",
                enabled = enabled,
                onClick = { onDigitClick("0") },
                modifier = Modifier.weight(1f),
            )

            PinBackspaceKey(
                enabled = enabled && backspaceEnabled,
                onClick = onBackspaceClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PinDigitKey(
    digit: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "pin_key_scale_$digit",
    )

    Box(
        modifier = modifier
            .heightIn(min = DompetkuDimens.PinKeyMinHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(DompetkuRadii.CardLarge)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(
                    bounded = true,
                    color = DompetkuColors.Primary,
                ),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digit,
            style = DompetkuTextStyles.PinDigit,
            color = DompetkuColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PinBackspaceKey(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "pin_backspace_scale",
    )
    val contentDesc = stringResource(R.string.cd_pin_backspace)

    Box(
        modifier = modifier
            .heightIn(min = DompetkuDimens.PinKeyMinHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(DompetkuRadii.CardLarge)
            .semantics { contentDescription = contentDesc }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(
                    bounded = true,
                    color = DompetkuColors.Primary,
                ),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_pin_backspace),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 320)
@Composable
private fun PinPadPreview320() {
    DompetkuTheme {
        Column(
            modifier = Modifier
                .background(DompetkuColors.Background)
                .padding(DompetkuDimens.SpaceMd),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PinDotsIndicator(enteredLength = 3)
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            PinPad(
                onDigitClick = {},
                onBackspaceClick = {},
                leftActionLabel = "Lupa PIN?",
                onLeftActionClick = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun PinPadPreview360() {
    DompetkuTheme {
        Column(
            modifier = Modifier
                .background(DompetkuColors.Background)
                .padding(DompetkuDimens.SpaceMd),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PinDotsIndicator(enteredLength = 6, isError = true)
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            PinPad(
                onDigitClick = {},
                onBackspaceClick = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, fontScale = 1.3f)
@Composable
private fun PinPadPreview412LargeFont() {
    DompetkuTheme {
        Column(
            modifier = Modifier
                .background(DompetkuColors.Background)
                .padding(DompetkuDimens.SpaceMd),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PinDotsIndicator(enteredLength = 4)
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            PinPad(
                onDigitClick = {},
                onBackspaceClick = {},
                leftActionLabel = "Lupa PIN?",
                onLeftActionClick = {},
            )
        }
    }
}

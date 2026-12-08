package id.dompetku.dompetku.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.LocalReduceMotion

private enum class PrimaryButtonVisualState {
    IDLE,
    LOADING,
    SUCCESS,
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    success: Boolean = false,
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !loading && !success && !reduceMotion) 0.97f else 1f,
        animationSpec = if (reduceMotion) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            tween(durationMillis = 100)
        },
        label = "primary_button_scale",
    )

    val visualState = when {
        success -> PrimaryButtonVisualState.SUCCESS
        loading -> PrimaryButtonVisualState.LOADING
        else -> PrimaryButtonVisualState.IDLE
    }

    val containerColor by animateColorAsState(
        targetValue = when {
            success -> DompetkuColors.Income
            enabled || loading -> DompetkuColors.Primary
            else -> DompetkuColors.DisabledContainer
        },
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 200),
        label = "primary_button_bg",
    )

    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DompetkuDimens.ButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        enabled = enabled && !loading && !success,
        shape = DompetkuRadii.Pill,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = if (success) DompetkuColors.Surface else DompetkuColors.OnPrimaryDark,
            disabledContainerColor = if (loading || success) containerColor else DompetkuColors.DisabledContainer,
            disabledContentColor = if (success) {
                DompetkuColors.Surface
            } else if (loading) {
                DompetkuColors.OnPrimaryDark
            } else {
                DompetkuColors.DisabledContent
            },
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        contentPadding = PaddingValues(
            horizontal = DompetkuDimens.SpaceLg,
            vertical = DompetkuDimens.SpaceSm,
        ),
    ) {
        AnimatedContent(
            targetState = visualState,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.9f)) togetherWith fadeOut(tween(120))
                }
            },
            label = "primary_button_state",
        ) { state ->
            when (state) {
                PrimaryButtonVisualState.LOADING -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = DompetkuColors.OnPrimaryDark,
                        )
                        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
                        Text(
                            text = text,
                            style = DompetkuTextStyles.ButtonLabel,
                            color = DompetkuColors.OnPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                PrimaryButtonVisualState.SUCCESS -> {
                    InlineButtonCheckmark(color = DompetkuColors.Surface)
                }

                PrimaryButtonVisualState.IDLE -> {
                    Text(
                        text = text,
                        style = DompetkuTextStyles.ButtonLabel,
                        color = if (enabled) {
                            DompetkuColors.OnPrimaryDark
                        } else {
                            DompetkuColors.DisabledContent
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineButtonCheckmark(color: Color) {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            progress.animateTo(1f, animationSpec = tween(durationMillis = 260))
        }
    }

    Canvas(modifier = Modifier.size(22.dp)) {
        val fullPath = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.76f)
            lineTo(size.width * 0.84f, size.height * 0.28f)
        }
        val measure = PathMeasure().apply { setPath(fullPath, false) }
        val partialPath = Path()
        measure.getSegment(0f, measure.length * progress.value, partialPath, true)
        drawPath(
            path = partialPath,
            color = color,
            style = Stroke(
                width = 2.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
fun SecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !loading && !reduceMotion) 0.97f else 1f,
        animationSpec = if (reduceMotion) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            tween(durationMillis = 100)
        },
        label = "secondary_button_scale",
    )

    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DompetkuDimens.ButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        enabled = enabled && !loading,
        shape = DompetkuRadii.Pill,
        interactionSource = interactionSource,
        border = BorderStroke(
            width = DompetkuDimens.BorderWidthThin,
            color = DompetkuColors.BorderSubtle,
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = DompetkuColors.Surface,
            contentColor = DompetkuColors.TextPrimary,
            disabledContainerColor = DompetkuColors.DisabledContainer,
            disabledContentColor = DompetkuColors.DisabledContent,
        ),
        contentPadding = PaddingValues(
            horizontal = DompetkuDimens.SpaceLg,
            vertical = DompetkuDimens.SpaceSm,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.2.dp,
                    color = DompetkuColors.TextPrimary,
                )
                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
            } else if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
            }
            Text(
                text = text,
                style = DompetkuTextStyles.ButtonLabel,
                color = if (enabled && !loading) {
                    DompetkuColors.TextPrimary
                } else {
                    DompetkuColors.DisabledContent
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun PrimaryButtonPreview() {
    DompetkuTheme {
        PrimaryButton(
            text = "Masuk dengan OTP SMS",
            onClick = {},
        )
    }
}

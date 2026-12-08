package id.dompetku.dompetku.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !loading) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "primary_button_scale",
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
        enabled = enabled && !loading,
        shape = DompetkuRadii.Pill,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = DompetkuColors.Primary,
            contentColor = DompetkuColors.OnPrimaryDark,
            disabledContainerColor = DompetkuColors.DisabledContainer,
            disabledContentColor = DompetkuColors.DisabledContent,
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.2.dp,
                    color = DompetkuColors.OnPrimaryDark,
                )
                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
            }
            Text(
                text = text,
                style = DompetkuTextStyles.ButtonLabel,
                color = if (enabled && !loading) {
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

@Composable
fun SecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !loading) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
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

package id.dompetku.dompetku.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.LocalReduceMotion
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.util.RupiahFormat
import kotlin.math.roundToLong

/**
 * Aturan interpolasi saldo `Long` murni tanpa kehilangan presisi `Float` 24-bit
 * untuk nominal Rupiah besar (> Rp16.777.216), mematuhi ARSITEKTUR.md K6.
 */
object HideBalanceRules {
    fun interpolateAmount(from: Long, to: Long, fraction: Float): Long {
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped <= 0f) return from
        if (clamped >= 1f) return to
        val delta = to.toDouble() - from.toDouble()
        return (from.toDouble() + delta * clamped.toDouble()).roundToLong()
    }
}

/**
 * Menampilkan nominal Rupiah dengan animasi menghitung naik/turun saat saldo berubah
 * serta transisi halus saat disembunyikan/ditampilkan via ikon mata (ARSITEKTUR.md bagian 5).
 */
@Composable
fun HideBalanceText(
    amount: Long,
    hidden: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = DompetkuTextStyles.CardHeader,
    color: Color = DompetkuColors.TextHeading,
    showEyeToggle: Boolean = false,
    onToggleHidden: (() -> Unit)? = null,
    eyeIconSize: Dp = 24.dp,
    animateFromZeroOnFirstLoad: Boolean = true,
) {
    val reduceMotion = LocalReduceMotion.current
    var fromAmount by remember {
        mutableLongStateOf(if (animateFromZeroOnFirstLoad && !reduceMotion && amount > 0L) 0L else amount)
    }
    var targetAmount by remember { mutableLongStateOf(amount) }
    val progress = remember {
        Animatable(if (animateFromZeroOnFirstLoad && !reduceMotion && amount > 0L) 0f else 1f)
    }
    var hasInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(amount, reduceMotion) {
        if (reduceMotion || (!animateFromZeroOnFirstLoad && !hasInitialized)) {
            fromAmount = amount
            targetAmount = amount
            progress.snapTo(1f)
        } else {
            val currentDisplayed = if (!hasInitialized && animateFromZeroOnFirstLoad && amount > 0L) {
                0L
            } else {
                HideBalanceRules.interpolateAmount(fromAmount, targetAmount, progress.value)
            }
            fromAmount = currentDisplayed
            targetAmount = amount
            if (currentDisplayed == amount) {
                progress.snapTo(1f)
            } else {
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 560,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        }
        hasInitialized = true
    }

    val displayedAmount = if (reduceMotion) {
        amount
    } else {
        HideBalanceRules.interpolateAmount(fromAmount, targetAmount, progress.value)
    }
    val formattedText = RupiahFormat.format(displayedAmount)
    val maskedText = stringResource(R.string.balance_masked)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
    ) {
        AnimatedContent(
            targetState = hidden,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (slideInVertically(tween(180)) { if (targetState) -it / 2 else it / 2 } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically(tween(140)) { if (targetState) it / 2 else -it / 2 } + fadeOut(tween(140)))
                }
            },
            label = "hide_balance_toggle",
        ) { isHidden ->
            Text(
                text = if (isHidden) maskedText else formattedText,
                style = style.copy(fontFeatureSettings = "tnum"),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (showEyeToggle && onToggleHidden != null) {
            AnimatedEyeToggle(
                hidden = hidden,
                onToggle = onToggleHidden,
                iconSize = eyeIconSize,
            )
        }
    }
}

/**
 * Tombol ikon mata dengan animasi crossfade + skala pegas halus saat toggle sembunyi/tampil saldo.
 */
@Composable
fun AnimatedEyeToggle(
    hidden: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    touchTargetSize: Dp = 36.dp,
    iconTint: Color? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    Box(
        modifier = modifier
            .size(touchTargetSize)
            .clip(CircleShape)
            .pressScaleClickable(
                pressedScale = 0.88f,
                role = Role.Button,
                indication = null,
                hapticFeedback = true,
                onClick = onToggle,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = hidden,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.78f, animationSpec = tween(180))) togetherWith
                        (fadeOut(tween(140)) + scaleOut(targetScale = 0.78f, animationSpec = tween(140)))
                }
            },
            label = "eye_icon_crossfade",
        ) { isHidden ->
            Image(
                painter = painterResource(
                    id = if (isHidden) R.drawable.ic_eye_open else R.drawable.ic_eye_closed,
                ),
                contentDescription = stringResource(
                    if (isHidden) R.string.cd_show_balance else R.string.cd_hide_balance,
                ),
                colorFilter = iconTint?.let { ColorFilter.tint(it) },
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HideBalanceTextPreview() {
    DompetkuTheme {
        HideBalanceText(
            amount = 12_665_045L,
            hidden = false,
            showEyeToggle = true,
            onToggleHidden = {},
        )
    }
}

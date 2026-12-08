package id.dompetku.dompetku.core.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Radius sudut terkalibrasi dari hasil scan kurva pojok piksel screenshot
 * (docs/DESIGN_SPEC.md bagian 4.1).
 */
object DompetkuRadii {
    val SearchField = RoundedCornerShape(10.dp)
    val FeatureTile = RoundedCornerShape(10.dp)
    val CardSmall = RoundedCornerShape(12.dp)
    val CardMedium = RoundedCornerShape(14.dp)
    val CardLarge = RoundedCornerShape(16.dp)
    val BottomSheetTop = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val InputField = RoundedCornerShape(12.dp)
    val Pill = CircleShape
}

val DompetkuShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = DompetkuRadii.FeatureTile,
    medium = DompetkuRadii.CardSmall,
    large = DompetkuRadii.CardMedium,
    extraLarge = DompetkuRadii.CardLarge,
)

/**
 * Token jarak dan dimensi standar (docs/DESIGN_SPEC.md bagian 4.3 & 5).
 */
object DompetkuDimens {
    val SpaceXxs = 4.dp
    val SpaceXs = 8.dp
    val SpaceSm = 12.dp
    val SpaceMd = 16.dp
    val SpaceLg = 20.dp
    val SpaceXl = 24.dp
    val SpaceXxl = 32.dp

    val ScreenPaddingH = 16.dp
    val HeaderActionGap = 2.dp
    val HeaderTitleTopOffset = 22.dp
    val HeaderTitleBottomGap = 16.dp
    val HeaderGlowHeight = 136.dp
    val SectionGap = 24.dp

    val SearchBarHeight = 42.dp
    val FilterChipHeight = 36.dp
    val AsetCardMinHeight = 62.dp
    val PocketCardMinHeight = 152.dp
    val PocketPickerCardMinHeight = 150.dp
    val PocketIconSize = 54.dp
    val PocketGridGapH = 16.dp
    val PocketGridGapV = 18.dp
    val PromoBannerMinHeight = 60.dp

    val BottomBarMinHeight = 66.dp
    val BottomBarIconSize = 29.dp
    val BottomBarActiveLift = 2.dp
    val BottomBarIconLabelGap = 4.dp

    val ButtonHeight = 52.dp
    val InputHeight = 52.dp
    val IconButtonTouchTarget = 44.dp

    val CardShadowElevation = 8.dp
    val CardShadowSubtleElevation = 2.dp
    val BorderWidthThin = 1.dp
    val BorderWidthFocus = 1.5.dp
    val BorderWidthStrong = 2.dp

    val PinDotSize = 14.dp
    val PinDotSpacing = 16.dp
    val PinKeyMinWidth = 64.dp
    val PinKeyMinHeight = 56.dp
}

fun Modifier.softCardShadow(
    shape: Shape = DompetkuRadii.CardSmall,
    elevation: Dp = DompetkuDimens.CardShadowElevation,
): Modifier = shadow(
    elevation = elevation,
    shape = shape,
    ambientColor = DompetkuColors.ShadowAmbient,
    spotColor = DompetkuColors.ShadowSpot,
    clip = false,
)

fun Modifier.subtleCardShadow(
    shape: Shape = DompetkuRadii.CardMedium,
    elevation: Dp = DompetkuDimens.CardShadowSubtleElevation,
): Modifier = shadow(
    elevation = elevation,
    shape = shape,
    ambientColor = DompetkuColors.ShadowSubtle,
    spotColor = DompetkuColors.ShadowSubtle,
    clip = false,
)

/**
 * Efek tekan halus (mengecil 0.97x saat ditekan lalu memantul kembali) untuk kartu dan tombol.
 * Patuh pada pengaturan sistem "Hapus animasi" melalui [LocalReduceMotion].
 */
@Composable
fun Modifier.pressScaleClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    role: Role? = null,
    indication: Indication? = ripple(bounded = true, color = DompetkuColors.Primary),
    onClick: () -> Unit,
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) pressedScale else 1f,
        animationSpec = if (reduceMotion) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        },
        label = "press_scale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = indication,
            role = role,
            onClick = onClick,
        )
}

/**
 * Gradien radial eliptis amber-emas pojok kanan-atas yang menembus area status bar edge-to-edge,
 * terkalibrasi terhadap sampling piksel 2D dari Dompet.jpeg, Transaksi.jpeg, dan Kartu.jpeg
 * (docs/DESIGN_SPEC.md bagian 2.1): memudar mulus ke #F9F9F9 tanpa tepi keras ataupun abu-abu.
 */
fun Modifier.amberHeaderGlow(
    glowHeight: Dp = DompetkuDimens.HeaderGlowHeight,
): Modifier = drawBehind {
    val hPx = glowHeight.toPx().coerceAtMost(size.height)
    val wPx = size.width
    if (wPx > 0f && hPx > 0f) {
        val rx = wPx * 1.08f
        val scaleY = hPx / rx
        val ellipticalBrush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to DompetkuColors.PrimaryGlow,
                0.28f to DompetkuColors.PrimaryGlowGold,
                0.56f to DompetkuColors.PrimaryGlowMid,
                0.82f to DompetkuColors.PrimaryGlowSoft,
                1.00f to DompetkuColors.Background.copy(alpha = 0f),
            ),
            center = Offset(x = wPx, y = 0f),
            radius = rx,
        )
        withTransform({
            scale(scaleX = 1f, scaleY = scaleY, pivot = Offset.Zero)
        }) {
            drawRect(
                brush = ellipticalBrush,
                topLeft = Offset.Zero,
                size = Size(wPx, rx),
            )
        }
    }
}

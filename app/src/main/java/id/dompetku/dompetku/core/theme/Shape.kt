package id.dompetku.dompetku.core.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
    val HeaderTitleTopOffset = 22.dp
    val HeaderTitleBottomGap = 20.dp
    val HeaderGlowHeight = 180.dp
    val SectionGap = 24.dp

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
 * Gradien radial amber-emas pojok kanan-atas yang menembus area status bar edge-to-edge,
 * identik dengan hasil sampling kisi piksel 2D dari Dompet.jpeg, Transaksi.jpeg, dan Kartu.jpeg
 * (docs/DESIGN_SPEC.md bagian 2.1).
 */
fun Modifier.amberHeaderGlow(
    glowHeight: Dp = DompetkuDimens.HeaderGlowHeight,
): Modifier = composed {
    drawBehind {
        val hPx = glowHeight.toPx().coerceAtMost(size.height)
        val wPx = size.width
        if (wPx > 0f && hPx > 0f) {
            // Lapisan 1: cahaya radial utama dari pojok kanan-atas (#FD980A -> #FCD989 -> #FAEBD5 -> transparan)
            val primaryBrush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to DompetkuColors.PrimaryGlow,
                    0.34f to DompetkuColors.PrimaryGlowMid,
                    0.66f to DompetkuColors.PrimaryGlowSoft,
                    1.00f to Color.Transparent,
                ),
                center = Offset(x = wPx * 1.02f, y = -hPx * 0.14f),
                radius = wPx * 1.12f,
            )
            drawRect(
                brush = primaryBrush,
                topLeft = Offset.Zero,
                size = androidx.compose.ui.geometry.Size(wPx, hPx),
            )

            // Lapisan 2: sapuan hangat lembut melintang di sisi atas agar sudut kiri atas tetap #F9F2E8 lalu memudar ke #F9F9F9
            val topFadeBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to DompetkuColors.PrimaryGlowSoft.copy(alpha = 0.55f),
                    0.55f to DompetkuColors.PrimaryGlowSoft.copy(alpha = 0.15f),
                    1.00f to Color.Transparent,
                ),
                startY = 0f,
                endY = hPx * 0.72f,
            )
            drawRect(
                brush = topFadeBrush,
                topLeft = Offset.Zero,
                size = androidx.compose.ui.geometry.Size(wPx, hPx * 0.72f),
            )
        }
    }
}

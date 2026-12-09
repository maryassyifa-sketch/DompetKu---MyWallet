package id.dompetku.dompetku.core.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
 * Efek tekan halus (mengecil 0.96x-0.97x saat ditekan lalu memantul pegas kembali) untuk kartu dan tombol.
 * Patuh pada pengaturan sistem "Hapus animasi" melalui [LocalReduceMotion].
 */
@Composable
fun Modifier.pressScaleClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    role: Role? = null,
    indication: Indication? = ripple(bounded = true, color = DompetkuColors.Primary),
    hapticFeedback: Boolean = false,
    onClick: () -> Unit,
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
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
            onClick = {
                if (hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            },
        )
}

/**
 * Gradien radial eliptis 2-warna (amber hangat -> latar off-white) di pojok kanan-atas yang menembus
 * area status bar edge-to-edge, terkalibrasi terhadap sampling piksel Dompet.jpeg, Transaksi.jpeg,
 * dan Kartu.jpeg, dilengkapi aksen pola geometris sangat halus agar latar tidak polos.
 */
fun Modifier.amberHeaderGlow(
    glowHeight: Dp = DompetkuDimens.HeaderGlowHeight,
): Modifier = drawBehind {
    val hPx = glowHeight.toPx().coerceAtMost(size.height)
    val wPx = size.width
    if (wPx > 0f && hPx > 0f) {
        val rx = wPx * 1.12f
        val scaleY = hPx / rx
        // Maksimal 2 warna (PrimaryGlow amber -> Background off-white transparan)
        val ellipticalBrush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to DompetkuColors.PrimaryGlow,
                0.42f to DompetkuColors.PrimaryGlow.copy(alpha = 0.44f),
                0.76f to DompetkuColors.PrimaryGlow.copy(alpha = 0.14f),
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

        // Pola lingkaran tipis geometris halus pada sudut kanan-atas glow
        val arcCenter = Offset(wPx * 0.94f, hPx * 0.18f)
        drawCircle(
            color = DompetkuColors.Surface.copy(alpha = 0.22f),
            radius = hPx * 0.42f,
            center = arcCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
        drawCircle(
            color = DompetkuColors.Surface.copy(alpha = 0.14f),
            radius = hPx * 0.68f,
            center = arcCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

/**
 * Latar utama aplikasi yang diperkaya:
 * - Maksimal 2 warna gradasi (Amber hangat -> Background off-white #F9F9F9) di pojok kanan-atas
 *   serta pendaran hangat sangat lembut di area bawah agar keseluruhan kanvas terasa hidup dan premium.
 * - Pola geometris halus (dot-grid & busur orbit tipis beropasitas rendah) di area latar kosong
 *   supaya bagian polos tetap bertekstur tanpa mengganggu tampilan referensi.
 */
fun Modifier.dompetkuAmbientBackground(
    headerGlowHeight: Dp = DompetkuDimens.HeaderGlowHeight,
): Modifier = this
    .amberHeaderGlow(glowHeight = headerGlowHeight)
    .drawBehind {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@drawBehind

        // Gradasi 2-warna kedua yang lembut di pojok kiri-bawah (ketat 2 warna: PrimaryGlow -> Background)
        val bottomRadius = w * 1.02f
        val bottomGlow = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to DompetkuColors.PrimaryGlow.copy(alpha = 0.22f),
                0.48f to DompetkuColors.PrimaryGlow.copy(alpha = 0.09f),
                1.00f to DompetkuColors.Background.copy(alpha = 0f),
            ),
            center = Offset(x = w * 0.04f, y = h * 0.90f),
            radius = bottomRadius,
        )
        drawRect(
            brush = bottomGlow,
            topLeft = Offset(0f, (h - bottomRadius).coerceAtLeast(0f)),
            size = Size(w, bottomRadius.coerceAtMost(h)),
        )

        // Pola titik halus (micro dot matrix) di area kosong & polos yang terasa hangat namun tetap ringan
        val step = 16.dp.toPx()
        val dotRadius = 1.45.dp.toPx()
        val dotBaseColor = DompetkuColors.PatternAmber

        // Klaster titik dekoratif sisi kanan-atas/tengah
        val topRightCols = 6
        val topRightRows = 5
        val startXTop = w - (topRightCols * step) - 10.dp.toPx()
        val startYTop = headerGlowHeight.toPx() * 0.56f
        for (row in 0 until topRightRows) {
            for (col in 0 until topRightCols) {
                val fade = (col + 1).toFloat() / topRightCols * (1f - row.toFloat() / (topRightRows + 1))
                drawCircle(
                    color = dotBaseColor.copy(alpha = 0.16f * fade),
                    radius = dotRadius,
                    center = Offset(startXTop + col * step, startYTop + row * step),
                )
            }
        }

        // Klaster titik dekoratif sisi kiri-tengah (menghidupkan ruang polos samping kartu)
        val midLeftCols = 4
        val midLeftRows = 5
        val startXMid = 12.dp.toPx()
        val startYMid = h * 0.38f
        for (row in 0 until midLeftRows) {
            for (col in 0 until midLeftCols) {
                val fade = (1f - col.toFloat() / (midLeftCols + 1)) * (1f - kotlin.math.abs(row - 2f) / 3.2f)
                drawCircle(
                    color = dotBaseColor.copy(alpha = 0.12f * fade.coerceAtLeast(0f)),
                    radius = dotRadius,
                    center = Offset(startXMid + col * step, startYMid + row * step),
                )
            }
        }

        // Klaster titik dekoratif sisi kiri-bawah (menghidupkan ruang polos di atas bottom bar)
        val bottomCols = 7
        val bottomRows = 5
        val startXBottom = 14.dp.toPx()
        val startYBottom = (h - bottomRows * step - 88.dp.toPx()).coerceAtLeast(headerGlowHeight.toPx())
        for (row in 0 until bottomRows) {
            for (col in 0 until bottomCols) {
                val fade = (1f - col.toFloat() / (bottomCols + 1)) * ((row + 1).toFloat() / bottomRows)
                drawCircle(
                    color = dotBaseColor.copy(alpha = 0.15f * fade),
                    radius = dotRadius,
                    center = Offset(startXBottom + col * step, startYBottom + row * step),
                )
            }
        }

        // Busur konsentris tipis di ruang tengah-kanan (menambah kedalaman di bagian polos)
        val orbitCenter = Offset(w * 1.04f, h * 0.56f)
        drawCircle(
            color = DompetkuColors.PatternAmber.copy(alpha = 0.11f),
            radius = w * 0.30f,
            center = orbitCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
        drawCircle(
            color = DompetkuColors.PatternAmber.copy(alpha = 0.08f),
            radius = w * 0.44f,
            center = orbitCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
    }

/**
 * Pola titik geometris halus untuk permukaan kartu atau area kosong agar tidak terlihat polos.
 */
fun Modifier.subtleDotPattern(
    dotColor: Color = DompetkuColors.PatternAmber.copy(alpha = 0.08f),
    spacing: Dp = 14.dp,
    dotRadius: Dp = 1.3.dp,
    columns: Int = 5,
    rows: Int = 4,
    alignEnd: Boolean = true,
): Modifier = drawBehind {
    val step = spacing.toPx()
    val r = dotRadius.toPx()
    val startX = if (alignEnd) {
        (size.width - (columns - 1) * step - 12.dp.toPx()).coerceAtLeast(8.dp.toPx())
    } else {
        12.dp.toPx()
    }
    val startY = 12.dp.toPx()
    for (row in 0 until rows) {
        for (col in 0 until columns) {
            val weight = if (alignEnd) {
                ((col + 1).toFloat() / columns) * (1f - row.toFloat() / (rows + 1))
            } else {
                (1f - col.toFloat() / (columns + 1)) * (1f - row.toFloat() / (rows + 1))
            }
            val cx = startX + col * step
            val cy = startY + row * step
            if (cx in 0f..size.width && cy in 0f..size.height) {
                drawCircle(
                    color = dotColor.copy(alpha = dotColor.alpha * weight),
                    radius = r,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

/**
 * Animasi masuk bertahap (fade + slide naik halus) untuk seksi, kartu, atau tile grid.
 * Patuh penuh pada pengaturan sistem "Hapus animasi" melalui [LocalReduceMotion].
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    stepDelayMs: Int = 42,
    initialOffsetYDp: Dp = 14.dp,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val alpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val offsetY = remember { Animatable(if (reduceMotion) 0f else initialOffsetYDp.value) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            alpha.snapTo(1f)
            offsetY.snapTo(0f)
        } else {
            delay((index.coerceAtMost(8) * stepDelayMs).toLong())
            launch {
                alpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                )
            }
            launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value * density
        },
    ) {
        content()
    }
}

/**
 * Mengukur teks secara horizontal terlebih dahulu lalu merotasi -90° dengan menukar lebar & tinggi
 * agar wordmark vertikal "Dompetku" pada kartu tidak pernah terpotong atau patah baris.
 */
fun Modifier.verticalRotatedWordmark(): Modifier = layout { measurable, constraints ->
    val rotatedConstraints = Constraints(
        minWidth = 0,
        maxWidth = constraints.maxHeight,
        minHeight = 0,
        maxHeight = constraints.maxWidth,
    )
    val placeable = measurable.measure(rotatedConstraints)
    layout(width = placeable.height, height = placeable.width) {
        placeable.placeWithLayer(
            x = (placeable.height - placeable.width) / 2,
            y = (placeable.width - placeable.height) / 2,
        ) {
            rotationZ = -90f
        }
    }
}

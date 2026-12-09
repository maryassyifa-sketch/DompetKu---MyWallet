package id.dompetku.dompetku.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.LocalReduceMotion
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.theme.subtleDotPattern

/**
 * State tampilan baku untuk layar tab kosong di M0 maupun layar penuh di milestone berikutnya.
 */
sealed interface TabScreenState {
    data object Loading : TabScreenState
    data object Empty : TabScreenState
    data class Error(val message: String? = null) : TabScreenState
    data object Content : TabScreenState
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int = R.drawable.ic_empty_state,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(shape = DompetkuRadii.CardLarge)
            .clip(DompetkuRadii.CardLarge)
            .background(DompetkuColors.Surface)
            .subtleDotPattern(columns = 6, rows = 4, alignEnd = true)
            .subtleDotPattern(columns = 4, rows = 3, alignEnd = false)
            .padding(
                horizontal = DompetkuDimens.SpaceXl,
                vertical = DompetkuDimens.SpaceXxl,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = stringResource(R.string.cd_empty_illustration),
            modifier = Modifier.size(64.dp),
        )
        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
        Text(
            text = title,
            style = DompetkuTextStyles.CardHeader,
            color = DompetkuColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
        Text(
            text = subtitle,
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextMuted,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            PrimaryButton(
                text = actionLabel,
                onClick = onActionClick,
            )
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.state_error_title),
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DompetkuRadii.CardLarge)
            .background(DompetkuColors.ExpenseContainer)
            .padding(DompetkuDimens.SpaceLg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_error_state),
            contentDescription = stringResource(R.string.cd_error_illustration),
            modifier = Modifier.size(44.dp),
        )
        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
        Text(
            text = title,
            style = DompetkuTextStyles.CardHeader,
            color = DompetkuColors.Expense,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXxs))
        Text(
            text = message,
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
            PrimaryButton(
                text = stringResource(R.string.action_retry),
                onClick = onRetry,
            )
        }
    }
}

@Composable
fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val isActionable = onActionClick != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.ExpenseContainer)
            .then(
                if (isActionable) {
                    Modifier.pressScaleClickable(
                        pressedScale = 0.98f,
                        role = Role.Button,
                        hapticFeedback = true,
                        onClick = onActionClick,
                    )
                } else {
                    Modifier
                },
            )
            .padding(
                horizontal = DompetkuDimens.SpaceMd,
                vertical = DompetkuDimens.SpaceSm,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_error_state),
            contentDescription = stringResource(R.string.cd_error_illustration),
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
        Text(
            text = message,
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.Expense,
            modifier = Modifier.weight(1f),
        )
        if (!actionLabel.isNullOrBlank() && isActionable) {
            Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
            Box(
                modifier = Modifier
                    .clip(DompetkuRadii.Pill)
                    .background(DompetkuColors.Surface)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = DompetkuTextStyles.TileLabel,
                    color = DompetkuColors.Expense,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun LoadingStateSkeleton(
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val shimmerBrush = if (reduceMotion) {
        Brush.linearGradient(
            colors = listOf(DompetkuColors.ShimmerBase, DompetkuColors.ShimmerBase),
        )
    } else {
        val transition = rememberInfiniteTransition(label = "shimmer_transition")
        val shimmerOffset by transition.animateFloat(
            initialValue = -300f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "shimmer_offset",
        )
        Brush.linearGradient(
            colors = listOf(
                DompetkuColors.ShimmerBase,
                DompetkuColors.ShimmerHighlight,
                DompetkuColors.ShimmerBase,
            ),
            start = Offset(shimmerOffset, 0f),
            end = Offset(shimmerOffset + 260f, 160f),
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceMd),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(DompetkuRadii.CardSmall)
                .background(shimmerBrush),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceMd),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(148.dp)
                    .clip(DompetkuRadii.CardSmall)
                    .background(shimmerBrush),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(148.dp)
                    .clip(DompetkuRadii.CardSmall)
                    .background(shimmerBrush),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(DompetkuRadii.CardSmall)
                .background(shimmerBrush),
        )
        Text(
            text = stringResource(R.string.state_loading),
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

/**
 * Animasi centang Canvas progresif (PathMeasure + lingkaran pegas) untuk konfirmasi sukses
 * (pembuatan dompet, catat transaksi, dan transfer). Patuh pada [LocalReduceMotion].
 */
@Composable
fun SuccessCheckmarkBadge(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    circleColor: Color = DompetkuColors.Income,
    checkColor: Color = DompetkuColors.Surface,
) {
    val reduceMotion = LocalReduceMotion.current
    val circleScale = remember { Animatable(if (reduceMotion) 1f else 0.4f) }
    val checkProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            circleScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            checkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360),
            )
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = circleScale.value
                scaleY = circleScale.value
            }
            .clip(CircleShape)
            .background(circleColor),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val path = Path().apply {
                moveTo(this@Canvas.size.width * 0.14f, this@Canvas.size.height * 0.52f)
                lineTo(this@Canvas.size.width * 0.40f, this@Canvas.size.height * 0.78f)
                lineTo(this@Canvas.size.width * 0.86f, this@Canvas.size.height * 0.24f)
            }
            val measure = PathMeasure().apply { setPath(path, false) }
            val drawn = Path()
            measure.getSegment(0f, measure.length * checkProgress.value, drawn, true)
            drawPath(
                path = drawn,
                color = checkColor,
                style = Stroke(
                    width = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

/**
 * Bottom sheet konsisten untuk semua fitur "Segera hadir" di luar MVP (ARSITEKTUR.md K7).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComingSoonBottomSheet(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    @DrawableRes iconRes: Int? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DompetkuColors.Surface,
        shape = DompetkuRadii.BottomSheetTop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .subtleDotPattern(columns = 5, rows = 3, alignEnd = true)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(
                    horizontal = DompetkuDimens.SpaceXl,
                    vertical = DompetkuDimens.SpaceMd,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(modifier = Modifier.size(36.dp))
                Box(
                    modifier = Modifier
                        .clip(DompetkuRadii.Pill)
                        .background(DompetkuColors.BadgeComingSoonBg)
                        .padding(horizontal = DompetkuDimens.SpaceMd, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.badge_coming_soon),
                        style = DompetkuTextStyles.PillLabel,
                        color = DompetkuColors.BadgeComingSoonText,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(DompetkuColors.SurfaceInput)
                        .pressScaleClickable(
                            pressedScale = 0.9f,
                            role = Role.Button,
                            onClick = onDismiss,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = stringResource(R.string.action_cancel),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            if (iconRes != null) {
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(DompetkuRadii.CardLarge)
                        .background(DompetkuColors.AmberSurfaceSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
            Text(
                text = title,
                style = DompetkuTextStyles.PinTitle,
                color = DompetkuColors.TextHeading,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
            Text(
                text = description,
                style = DompetkuTextStyles.InputBody,
                color = DompetkuColors.TextMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                PrimaryButton(
                    text = secondaryActionLabel,
                    onClick = {
                        onDismiss()
                        onSecondaryAction()
                    },
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                SecondaryPillButton(
                    text = stringResource(R.string.action_understood),
                    onClick = onDismiss,
                )
            } else {
                PrimaryButton(
                    text = stringResource(R.string.action_understood),
                    onClick = onDismiss,
                )
            }
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
        }
    }
}

/**
 * Bottom sheet konfirmasi sukses dengan animasi centang Canvas + baris ringkasan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionSuccessSheet(
    title: String,
    subtitle: String,
    details: List<Pair<String, String>>,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    onDismiss: () -> Unit,
    secondaryButtonText: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DompetkuColors.Surface,
        shape = DompetkuRadii.BottomSheetTop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(
                    horizontal = DompetkuDimens.SpaceXl,
                    vertical = DompetkuDimens.SpaceMd,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SuccessCheckmarkBadge()
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
            Text(
                text = title,
                style = DompetkuTextStyles.PinTitle,
                color = DompetkuColors.TextHeading,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXxs))
            Text(
                text = subtitle,
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextMuted,
                textAlign = TextAlign.Center,
            )
            if (details.isNotEmpty()) {
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DompetkuRadii.CardMedium)
                        .background(DompetkuColors.Background)
                        .padding(DompetkuDimens.SpaceMd),
                    verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                ) {
                    details.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = DompetkuTextStyles.PocketSubtitle,
                                color = DompetkuColors.TextSecondary,
                            )
                            Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                            Text(
                                text = value,
                                style = DompetkuTextStyles.PocketBalance,
                                color = DompetkuColors.TextPrimary,
                                textAlign = TextAlign.End,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            PrimaryButton(
                text = primaryButtonText,
                onClick = onPrimaryClick,
            )
            if (secondaryButtonText != null && onSecondaryClick != null) {
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                SecondaryPillButton(
                    text = secondaryButtonText,
                    onClick = onSecondaryClick,
                )
            }
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun EmptyStatePreview() {
    DompetkuTheme {
        Box(
            modifier = Modifier
                .background(DompetkuColors.Background)
                .padding(DompetkuDimens.SpaceMd),
        ) {
            EmptyState(
                title = "Daftar Dompet Belum Tersedia",
                subtitle = "Dompet Utama dan dompet provider akan tampil di sini pada tahap berikutnya.",
            )
        }
    }
}

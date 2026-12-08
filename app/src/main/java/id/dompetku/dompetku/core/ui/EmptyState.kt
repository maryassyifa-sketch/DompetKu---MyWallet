package id.dompetku.dompetku.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import id.dompetku.dompetku.core.theme.softCardShadow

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
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.ExpenseContainer)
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
        )
    }
}

@Composable
fun LoadingStateSkeleton(
    modifier: Modifier = Modifier,
) {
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
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            DompetkuColors.ShimmerBase,
            DompetkuColors.ShimmerHighlight,
            DompetkuColors.ShimmerBase,
        ),
        start = Offset(shimmerOffset, 0f),
        end = Offset(shimmerOffset + 260f, 160f),
    )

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

package id.dompetku.dompetku.core.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.navigation.Routes
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme

data class BottomNavTab(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val fillIconRes: Int,
    @param:DrawableRes val strokeIconRes: Int,
)

val DompetkuBottomTabs: List<BottomNavTab> = listOf(
    BottomNavTab(
        route = Routes.HOME,
        labelRes = R.string.nav_home,
        fillIconRes = R.drawable.ic_nav_home_fill,
        strokeIconRes = R.drawable.ic_nav_home_stroke,
    ),
    BottomNavTab(
        route = Routes.POCKETS,
        labelRes = R.string.nav_pockets,
        fillIconRes = R.drawable.ic_nav_pockets_fill,
        strokeIconRes = R.drawable.ic_nav_pockets_stroke,
    ),
    BottomNavTab(
        route = Routes.TRANSACTIONS,
        labelRes = R.string.nav_transactions,
        fillIconRes = R.drawable.ic_nav_transactions_fill,
        strokeIconRes = R.drawable.ic_nav_transactions_stroke,
    ),
    BottomNavTab(
        route = Routes.CARDS,
        labelRes = R.string.nav_cards,
        fillIconRes = R.drawable.ic_nav_cards_fill,
        strokeIconRes = R.drawable.ic_nav_cards_stroke,
    ),
    BottomNavTab(
        route = Routes.PROFILE,
        labelRes = R.string.nav_profile,
        fillIconRes = R.drawable.ic_nav_profile_fill,
        strokeIconRes = R.drawable.ic_nav_profile_stroke,
    ),
)

/**
 * Bottom bar 5 tab custom meniru langsung Navigasi.jpeg, Dompet.jpeg, Transaksi.jpeg, dan Kartu.jpeg:
 * - Latar #F9F9F9 menyatu dengan latar layar, tanpa indikator pil Material3.
 * - Ikon vektor custom dual-layer (isian abu #C9C9C9 -> amber #F4A118, stroke hitam tebal #000000).
 * - Tab aktif memantul lembut, terangkat 2 dp, dan label membesar serta lebih tebal.
 */
@Composable
fun AppBottomBar(
    currentRoute: String?,
    onTabSelected: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DompetkuColors.Background)
            .navigationBarsPadding(),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompactWidth = maxWidth < 345.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = DompetkuDimens.BottomBarMinHeight)
                    .padding(
                        horizontal = DompetkuDimens.SpaceXxs,
                        vertical = 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                DompetkuBottomTabs.forEach { tab ->
                    val isSelected = currentRoute == tab.route
                    BottomBarItem(
                        tab = tab,
                        selected = isSelected,
                        isCompactWidth = isCompactWidth,
                        onClick = { onTabSelected(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: BottomNavTab,
    selected: Boolean,
    isCompactWidth: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(tab.labelRes)
    val interactionSource = remember { MutableInteractionSource() }

    val fillTint by animateColorAsState(
        targetValue = if (selected) {
            DompetkuColors.IconActiveFill
        } else {
            DompetkuColors.IconInactiveFill
        },
        animationSpec = tween(durationMillis = 180),
        label = "nav_icon_fill_${tab.route}",
    )

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = 450f,
        ),
        label = "nav_icon_scale_${tab.route}",
    )

    val iconLift by animateDpAsState(
        targetValue = if (selected) -DompetkuDimens.BottomBarActiveLift else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 450f,
        ),
        label = "nav_icon_lift_${tab.route}",
    )

    val fontScale = LocalDensity.current.fontScale
    val baseActiveSp = when {
        isCompactWidth && fontScale > 1.15f -> 9.8.sp
        isCompactWidth || fontScale > 1.15f -> 11.sp
        else -> 12.5.sp
    }
    val baseInactiveSp = when {
        isCompactWidth && fontScale > 1.15f -> 8.8.sp
        isCompactWidth || fontScale > 1.15f -> 9.5.sp
        else -> 10.5.sp
    }
    val animatedFontSizeSp by animateFloatAsState(
        targetValue = if (selected) baseActiveSp.value else baseInactiveSp.value,
        animationSpec = tween(durationMillis = 160),
        label = "nav_label_size_${tab.route}",
    )

    val labelColor by animateColorAsState(
        targetValue = if (selected) {
            DompetkuColors.TextPrimary
        } else {
            DompetkuColors.TextInactiveNav
        },
        animationSpec = tween(durationMillis = 160),
        label = "nav_label_color_${tab.route}",
    )

    Column(
        modifier = modifier
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = DompetkuDimens.SpaceXxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(0, iconLift.roundToPx()) }
                .size(DompetkuDimens.BottomBarIconSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = tab.fillIconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(fillTint),
                modifier = Modifier.size(DompetkuDimens.BottomBarIconSize),
            )
            Image(
                painter = painterResource(id = tab.strokeIconRes),
                contentDescription = label,
                modifier = Modifier.size(DompetkuDimens.BottomBarIconSize),
            )
        }

        Spacer(modifier = Modifier.height(DompetkuDimens.BottomBarIconLabelGap))

        Text(
            text = label,
            style = (if (selected) DompetkuTextStyles.NavLabelActive else DompetkuTextStyles.NavLabelInactive)
                .copy(
                    fontSize = animatedFontSizeSp.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = labelColor,
                ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true, widthDp = 320)
@Composable
private fun AppBottomBarPreview320() {
    DompetkuTheme {
        AppBottomBar(currentRoute = Routes.POCKETS, onTabSelected = {})
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AppBottomBarPreview360() {
    DompetkuTheme {
        AppBottomBar(currentRoute = Routes.HOME, onTabSelected = {})
    }
}

@Preview(showBackground = true, widthDp = 412, fontScale = 1.3f)
@Composable
private fun AppBottomBarPreview412LargeFont() {
    DompetkuTheme {
        AppBottomBar(currentRoute = Routes.TRANSACTIONS, onTabSelected = {})
    }
}

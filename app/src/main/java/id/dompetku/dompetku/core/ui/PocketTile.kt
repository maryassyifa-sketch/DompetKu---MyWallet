package id.dompetku.dompetku.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.PlusJakartaSans
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.data.ProvidersCatalog
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.ProviderInfo

/**
 * Resolusi nama iconKey menjadi drawable vektor custom Dompetku.
 */
@DrawableRes
fun resolvePocketIconRes(iconKey: String, pocketType: String): Int = when (iconKey) {
    Pocket.ICON_KEY_MAIN -> R.drawable.ic_pocket_main
    "ic_pocket_pay" -> R.drawable.ic_pocket_pay
    "ic_pocket_savings" -> R.drawable.ic_pocket_savings
    "ic_pocket_cash" -> R.drawable.ic_pocket_cash
    "ic_pocket_goal" -> R.drawable.ic_pocket_goal
    "ic_pocket_travel" -> R.drawable.ic_pocket_travel
    else -> when (pocketType) {
        Pocket.TYPE_MAIN -> R.drawable.ic_pocket_main
        Pocket.TYPE_SAVINGS -> R.drawable.ic_pocket_savings
        Pocket.TYPE_CASH -> R.drawable.ic_pocket_cash
        else -> R.drawable.ic_pocket_pay
    }
}

/**
 * Logo provider buatan sendiri: lingkaran berwarna khas dengan inisial tebal bersih.
 */
@Composable
fun ProviderInitialBadge(
    provider: ProviderInfo,
    modifier: Modifier = Modifier,
    size: Dp = DompetkuDimens.PocketIconSize,
) {
    val fontSize = (size.value * 0.34f).sp
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(provider.colorHex)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = provider.initials,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
            color = if (provider.darkText) DompetkuColors.OnPrimaryDark else DompetkuColors.Surface,
            maxLines = 1,
        )
    }
}

/**
 * Avatar dompet: menampilkan badge inisial berwarna bila dompet berjenis `provider`,
 * atau ikon vektor custom flat-stroke untuk Dompet Utama, Bayar, Nabung, dan Tunai.
 */
@Composable
fun PocketAvatar(
    pocket: Pocket,
    modifier: Modifier = Modifier,
    size: Dp = DompetkuDimens.PocketIconSize,
) {
    val provider = if (pocket.type == Pocket.TYPE_PROVIDER) {
        ProvidersCatalog.findById(pocket.providerId)
    } else {
        null
    }

    if (provider != null) {
        ProviderInitialBadge(
            provider = provider,
            modifier = modifier,
            size = size,
        )
    } else {
        Image(
            painter = painterResource(id = resolvePocketIconRes(pocket.iconKey, pocket.type)),
            contentDescription = pocket.name,
            modifier = modifier.size(size),
        )
    }
}

/**
 * Kartu grid 2 kolom di tab Dompet, meniru proporsi, warna, dan hierarki piksel Dompet.jpeg:
 * - Latar SurfaceCream (#F7F7ED) untuk Dompet Utama, Surface (#FFFFFF) untuk dompet lainnya.
 * - Radius 12 dp + softCardShadow + efek tekan mengecil 0.97x.
 */
@Composable
fun PocketTile(
    pocket: Pocket,
    hideBalance: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardColor = if (pocket.primary) DompetkuColors.SurfaceCream else DompetkuColors.Surface
    val subtitleText = when {
        pocket.primary -> stringResource(R.string.pocket_subtitle_main)
        !pocket.accountLabel.isNullOrBlank() -> pocket.accountLabel
        pocket.type == Pocket.TYPE_PROVIDER -> stringResource(R.string.pocket_subtitle_manual)
        pocket.type == Pocket.TYPE_SAVINGS -> stringResource(R.string.pocket_type_savings)
        pocket.iconKey == "ic_pocket_pay" -> stringResource(R.string.pocket_type_pay)
        else -> stringResource(R.string.pocket_type_cash)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DompetkuDimens.PocketCardMinHeight)
            .softCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(cardColor)
            .pressScaleClickable(
                role = Role.Button,
                onClick = onClick,
            )
            .padding(DompetkuDimens.SpaceMd),
        verticalArrangement = Arrangement.Top,
    ) {
        PocketAvatar(
            pocket = pocket,
            size = DompetkuDimens.PocketIconSize,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = pocket.name,
            style = DompetkuTextStyles.PocketTitle,
            color = DompetkuColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = if (hideBalance) {
                stringResource(R.string.balance_masked_short)
            } else {
                RupiahFormat.format(pocket.balance)
            },
            style = DompetkuTextStyles.PocketBalance,
            color = DompetkuColors.TextHeading,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitleText,
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Kartu ajakan hubungkan provider (mis. "GoPay · Hubungkan GoPay") meniru kolom kanan baris 1 Dompet.jpeg.
 * Susunan sejajar horizontal dengan [PocketTile] (ikon 54dp -> jarak 14dp -> judul -> CTA tebal, tanpa baris ke-3).
 */
@Composable
fun UnlinkedProviderTile(
    provider: ProviderInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DompetkuDimens.PocketCardMinHeight)
            .softCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(
                role = Role.Button,
                onClick = onClick,
            )
            .padding(DompetkuDimens.SpaceMd),
        verticalArrangement = Arrangement.Top,
    ) {
        ProviderInitialBadge(
            provider = provider,
            size = DompetkuDimens.PocketIconSize,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = provider.name,
            style = DompetkuTextStyles.PocketTitle,
            color = DompetkuColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = stringResource(R.string.pocket_link_provider_cta, provider.name),
            style = DompetkuTextStyles.PocketBalance,
            color = DompetkuColors.TextHeading,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun PocketTilePreview() {
    DompetkuTheme {
        Row(
            modifier = Modifier
                .background(DompetkuColors.Background)
                .padding(DompetkuDimens.SpaceMd),
            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.PocketGridGapH),
        ) {
            PocketTile(
                pocket = Pocket(
                    id = "main",
                    name = "Dompet Utama",
                    type = Pocket.TYPE_MAIN,
                    balance = 3_000L,
                    iconKey = Pocket.ICON_KEY_MAIN,
                    primary = true,
                ),
                hideBalance = false,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            UnlinkedProviderTile(
                provider = ProvidersCatalog.findById(ProvidersCatalog.ID_GOPAY)!!,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
        }
    }
}

package id.dompetku.dompetku.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Tile grid fitur 4 kolom (dipakai di TransactionsScreen sesuai Transaksi.jpeg & ARSITEKTUR.md §5).
 * Menjaga proporsi tajam di lebar 320-420 dp dan skala font hingga 1.3x.
 */
@Composable
fun FeatureTile(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    comingSoon: Boolean = false,
    isCompactWidth: Boolean = false,
) {
    val fontScale = LocalDensity.current.fontScale
    val labelFontSize = when {
        isCompactWidth && fontScale > 1.15f -> 9.5.sp
        isCompactWidth -> 10.sp
        else -> 11.sp
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = if (isCompactWidth) 88.dp else 94.dp)
            .softCardShadow(shape = DompetkuRadii.FeatureTile)
            .clip(DompetkuRadii.FeatureTile)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(
                pressedScale = 0.94f,
                role = Role.Button,
                hapticFeedback = true,
                onClick = onClick,
            )
            .padding(
                horizontal = if (isCompactWidth) 6.dp else 8.dp,
                vertical = if (isCompactWidth) 8.dp else 10.dp,
            ),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start,
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = Modifier.size(if (isCompactWidth) 26.dp else 30.dp),
        )

        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (comingSoon) {
                ComingSoonMicroBadge(isCompact = isCompactWidth)
            }
            Text(
                text = label,
                style = DompetkuTextStyles.TileLabel.copy(
                    fontSize = labelFontSize,
                    lineHeight = (labelFontSize.value + 3f).sp,
                ),
                color = DompetkuColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tile shortcut kompak untuk kartu Shortcut 4x2 di Beranda (HomeScreen).
 */
@Composable
fun ShortcutTile(
    @DrawableRes iconRes: Int,
    label: String,
    iconBgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    comingSoon: Boolean = false,
    isCompactWidth: Boolean = false,
) {
    val fontScale = LocalDensity.current.fontScale
    val labelSize = when {
        isCompactWidth && fontScale > 1.15f -> 9.5.sp
        isCompactWidth -> 10.sp
        else -> 11.sp
    }

    Column(
        modifier = modifier
            .clip(DompetkuRadii.CardSmall)
            .pressScaleClickable(
                pressedScale = 0.92f,
                role = Role.Button,
                hapticFeedback = true,
                onClick = onClick,
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(
            modifier = Modifier
                .size(if (isCompactWidth) 42.dp else 46.dp)
                .clip(DompetkuRadii.CardSmall)
                .background(iconBgColor),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(if (isCompactWidth) 22.dp else 25.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = DompetkuTextStyles.TileLabel.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = labelSize,
                lineHeight = (labelSize.value + 3f).sp,
            ),
            color = DompetkuColors.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (comingSoon) {
            Spacer(modifier = Modifier.height(3.dp))
            ComingSoonMicroBadge(isCompact = true)
        }
    }
}

/**
 * Pil besar horizontal untuk "Tagih Uang" dan "Scan QRIS" pada Transaksi.jpeg.
 */
@Composable
fun TransactionPillButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    comingSoon: Boolean = true,
    isCompactWidth: Boolean = false,
) {
    Row(
        modifier = modifier
            .heightIn(min = if (isCompactWidth) 66.dp else 72.dp)
            .softCardShadow(shape = DompetkuRadii.Pill)
            .clip(DompetkuRadii.Pill)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(
                pressedScale = 0.95f,
                role = Role.Button,
                hapticFeedback = true,
                onClick = onClick,
            )
            .padding(
                horizontal = if (isCompactWidth) 12.dp else 16.dp,
                vertical = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = Modifier.size(if (isCompactWidth) 30.dp else 34.dp),
        )
        Spacer(modifier = Modifier.width(if (isCompactWidth) 8.dp else 10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = DompetkuTextStyles.PillLabel.copy(
                    fontSize = if (isCompactWidth) 12.sp else 13.sp,
                ),
                color = DompetkuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (comingSoon) {
                Spacer(modifier = Modifier.height(3.dp))
                ComingSoonMicroBadge(isCompact = isCompactWidth)
            }
        }
    }
}

/**
 * Badge mikro konsisten untuk seluruh fitur "Segera hadir" di Beranda dan Transaksi.
 */
@Composable
fun ComingSoonMicroBadge(
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    // Jaga agar teks "Segera hadir" tetap terbaca utuh tanpa elipsis di 320-420 dp dan fontScale <= 1.3x
    val baseSp = if (isCompact) 7.1f else 8.0f
    val textSize = (baseSp / fontScale.coerceAtMost(1.24f)).sp
    Box(
        modifier = modifier
            .clip(DompetkuRadii.Pill)
            .background(DompetkuColors.BadgeComingSoonBg)
            .padding(
                horizontal = if (isCompact) 3.5.dp else 5.dp,
                vertical = 2.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.badge_coming_soon),
            style = DompetkuTextStyles.BadgeMicro.copy(
                fontSize = textSize,
                lineHeight = (textSize.value + 2f).sp,
                letterSpacing = (-0.25).sp,
            ),
            color = DompetkuColors.BadgeComingSoonText,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Bottom sheet "Fitur Lainnya" terinspirasi dari referensi Transaksi - Fitur Lainnya,
 * mengelompokkan aksi aktif MVP Dompetku bersama layanan mendatang ("Segera hadir") termasuk Kurs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreFeaturesBottomSheet(
    onDismiss: () -> Unit,
    onTransferClick: () -> Unit,
    onAddIncomeClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onLinkProviderClick: () -> Unit,
    onComingSoonItemClick: (title: String, description: String, iconRes: Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isGridView by remember { mutableStateOf(true) }
    val reduceMotion = LocalReduceMotion.current

    val kursTitle = stringResource(R.string.trx_coming_soon_kurs_title)
    val kursDesc = stringResource(R.string.trx_coming_soon_kurs_desc)
    val pulsaDesc = stringResource(R.string.trx_coming_soon_pulsa_desc)
    val plnDesc = stringResource(R.string.trx_coming_soon_pln_desc)
    val internetDesc = stringResource(R.string.trx_coming_soon_internet_desc)
    val genericTemplate = stringResource(R.string.trx_coming_soon_generic_desc)

    val pulsaLabel = stringResource(R.string.more_features_topup_pulsa)
    val dataLabel = stringResource(R.string.more_features_topup_data)
    val plnLabel = stringResource(R.string.more_features_pln)
    val internetLabel = stringResource(R.string.trx_tile_internet)
    val ccLabel = stringResource(R.string.more_features_credit_card)
    val pdamLabel = stringResource(R.string.more_features_pdam)
    val zakatLabel = stringResource(R.string.more_features_zakat)
    val sedekahLabel = stringResource(R.string.more_features_sedekah)

    val activeItems = listOf(
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_transfer,
            label = stringResource(R.string.trx_tile_transfer),
            comingSoon = false,
            onClick = {
                onDismiss()
                onTransferClick()
            },
        ),
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_income,
            label = stringResource(R.string.trx_tile_income),
            comingSoon = false,
            onClick = {
                onDismiss()
                onAddIncomeClick()
            },
        ),
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_expense,
            label = stringResource(R.string.trx_tile_expense),
            comingSoon = false,
            onClick = {
                onDismiss()
                onAddExpenseClick()
            },
        ),
        MoreFeatureItem(
            iconRes = R.drawable.ic_receipt_doc,
            label = stringResource(R.string.trx_btn_history),
            comingSoon = false,
            onClick = {
                onDismiss()
                onHistoryClick()
            },
        ),
        MoreFeatureItem(
            iconRes = R.drawable.ic_pocket_pay,
            label = stringResource(R.string.pockets_menu_link),
            comingSoon = false,
            onClick = {
                onDismiss()
                onLinkProviderClick()
            },
        ),
    )

    val fxItems = listOf(
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_kurs,
            label = stringResource(R.string.home_shortcut_kurs),
            comingSoon = true,
            onClick = {
                onDismiss()
                onComingSoonItemClick(kursTitle, kursDesc, R.drawable.ic_feature_kurs)
            },
        ),
    )

    val mobileItems = listOf(
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_pulsa,
            label = pulsaLabel,
            comingSoon = true,
            onClick = {
                onDismiss()
                onComingSoonItemClick(pulsaLabel, pulsaDesc, R.drawable.ic_feature_pulsa)
            },
        ),
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_pulsa,
            label = dataLabel,
            comingSoon = true,
            onClick = {
                onDismiss()
                onComingSoonItemClick(dataLabel, pulsaDesc, R.drawable.ic_feature_pulsa)
            },
        ),
    )

    val billItems = listOf(
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_pln,
            label = plnLabel,
            comingSoon = true,
            onClick = {
                onDismiss()
                onComingSoonItemClick(plnLabel, plnDesc, R.drawable.ic_feature_pln)
            },
        ),
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_internet,
            label = internetLabel,
            comingSoon = true,
            onClick = {
                onDismiss()
                onComingSoonItemClick(internetLabel, internetDesc, R.drawable.ic_feature_internet)
            },
        ),
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_credit_card,
            label = ccLabel,
            comingSoon = true,
            onClick = {
                onDismiss()
                onComingSoonItemClick(
                    ccLabel,
                    String.format(genericTemplate, ccLabel),
                    R.drawable.ic_feature_credit_card,
                )
            },
        ),
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_water,
            label = pdamLabel,
            comingSoon = true,
            onClick = {
                onDismiss()
                onComingSoonItemClick(
                    pdamLabel,
                    String.format(genericTemplate, pdamLabel),
                    R.drawable.ic_feature_water,
                )
            },
        ),
    )

    val charityItems = listOf(
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_donate,
            label = zakatLabel,
            comingSoon = true,
            onClick = {
                onDismiss()
                onComingSoonItemClick(
                    zakatLabel,
                    String.format(genericTemplate, zakatLabel),
                    R.drawable.ic_feature_donate,
                )
            },
        ),
        MoreFeatureItem(
            iconRes = R.drawable.ic_feature_donate,
            label = sedekahLabel,
            comingSoon = true,
            onClick = {
                onDismiss()
                onComingSoonItemClick(
                    sedekahLabel,
                    String.format(genericTemplate, sedekahLabel),
                    R.drawable.ic_feature_donate,
                )
            },
        ),
    )

    val sections = listOf(
        stringResource(R.string.more_features_group_active) to activeItems,
        stringResource(R.string.more_features_group_fx) to fxItems,
        stringResource(R.string.more_features_group_mobile) to mobileItems,
        stringResource(R.string.more_features_group_bills) to billItems,
        stringResource(R.string.more_features_group_charity) to charityItems,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DompetkuColors.Surface,
        shape = DompetkuRadii.BottomSheetTop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .subtleDotPattern(columns = 6, rows = 3, alignEnd = true)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = DompetkuDimens.SpaceLg, vertical = DompetkuDimens.SpaceXs),
        ) {
            // Header: "Fitur Lainnya" + tombol ganti tampilan Kisi/Daftar (meniru referensi) + tutup
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.more_features_title),
                    style = DompetkuTextStyles.PinTitle,
                    color = DompetkuColors.TextHeading,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MoreFeaturesViewModeToggle(
                        isGridView = isGridView,
                        onSelectGrid = { isGridView = true },
                        onSelectList = { isGridView = false },
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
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
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            AnimatedContent(
                targetState = isGridView,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                    }
                },
                label = "more_features_layout_mode",
            ) { gridMode ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    sections.forEachIndexed { idx, (sectionTitle, items) ->
                        MoreFeatureSectionTitle(sectionTitle)
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                        if (gridMode) {
                            val rows = items.chunked(4)
                            rows.forEachIndexed { rowIdx, rowItems ->
                                MoreFeatureGridRow(items = rowItems)
                                if (rowIdx < rows.lastIndex) {
                                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items.forEach { item ->
                                    MoreFeatureListRow(item = item)
                                }
                            }
                        }
                        if (idx < sections.lastIndex) {
                            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
        }
    }
}

@Composable
private fun MoreFeaturesViewModeToggle(
    isGridView: Boolean,
    onSelectGrid: () -> Unit,
    onSelectList: () -> Unit,
) {
    val gridCd = stringResource(R.string.cd_more_features_view_grid)
    val listCd = stringResource(R.string.cd_more_features_view_list)
    Row(
        modifier = Modifier
            .clip(DompetkuRadii.Pill)
            .background(DompetkuColors.SurfaceInput)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 28.dp)
                .clip(DompetkuRadii.Pill)
                .background(if (isGridView) DompetkuColors.Surface else Color.Transparent)
                .semantics { contentDescription = gridCd }
                .pressScaleClickable(pressedScale = 0.9f, role = Role.Button, onClick = onSelectGrid),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(14.dp)) {
                val color = if (isGridView) DompetkuColors.TextHeading else DompetkuColors.TextSecondary
                val sq = size.width * 0.42f
                val gap = size.width * 0.16f
                val r = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                drawRoundRect(color, Offset(0f, 0f), Size(sq, sq), r)
                drawRoundRect(color, Offset(sq + gap, 0f), Size(sq, sq), r)
                drawRoundRect(color, Offset(0f, sq + gap), Size(sq, sq), r)
                drawRoundRect(color, Offset(sq + gap, sq + gap), Size(sq, sq), r)
            }
        }
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 28.dp)
                .clip(DompetkuRadii.Pill)
                .background(if (!isGridView) DompetkuColors.Surface else Color.Transparent)
                .semantics { contentDescription = listCd }
                .pressScaleClickable(pressedScale = 0.9f, role = Role.Button, onClick = onSelectList),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(14.dp)) {
                val color = if (!isGridView) DompetkuColors.TextHeading else DompetkuColors.TextSecondary
                val barH = size.height * 0.18f
                val r = CornerRadius(barH / 2f, barH / 2f)
                for (i in 0 until 3) {
                    val y = size.height * (0.12f + i * 0.34f)
                    drawRoundRect(color, Offset(0f, y), Size(size.width * 0.22f, barH), r)
                    drawRoundRect(color, Offset(size.width * 0.34f, y), Size(size.width * 0.66f, barH), r)
                }
            }
        }
    }
}

@Composable
private fun MoreFeatureListRow(item: MoreFeatureItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Background)
            .pressScaleClickable(
                pressedScale = 0.97f,
                role = Role.Button,
                hapticFeedback = true,
                onClick = item.onClick,
            )
            .padding(horizontal = DompetkuDimens.SpaceSm, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(id = item.iconRes),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
        )
        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
        Text(
            text = item.label,
            style = DompetkuTextStyles.InputBody,
            color = DompetkuColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (item.comingSoon) {
            Spacer(modifier = Modifier.width(8.dp))
            ComingSoonMicroBadge(isCompact = true)
        } else {
            Spacer(modifier = Modifier.width(8.dp))
            Image(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private data class MoreFeatureItem(
    @param:DrawableRes val iconRes: Int,
    val label: String,
    val comingSoon: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun MoreFeatureSectionTitle(title: String) {
    Text(
        text = title,
        style = DompetkuTextStyles.SectionTitle,
        color = DompetkuColors.TextHeading,
    )
}

@Composable
private fun MoreFeatureGridRow(items: List<MoreFeatureItem>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
    ) {
        for (slotIndex in 0 until 4) {
            val item = items.getOrNull(slotIndex)
            if (item != null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(DompetkuRadii.CardSmall)
                        .pressScaleClickable(
                            pressedScale = 0.93f,
                            role = Role.Button,
                            onClick = item.onClick,
                        )
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Image(
                        painter = painterResource(id = item.iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.label,
                        style = DompetkuTextStyles.TileLabel.copy(fontWeight = FontWeight.Medium),
                        color = DompetkuColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.comingSoon) {
                        Spacer(modifier = Modifier.height(3.dp))
                        ComingSoonMicroBadge(isCompact = true)
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun FeatureTilePreview() {
    DompetkuTheme(reduceMotionOverride = true) {
        Row(
            modifier = Modifier
                .background(DompetkuColors.Background)
                .padding(DompetkuDimens.SpaceMd),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FeatureTile(
                iconRes = R.drawable.ic_feature_transfer,
                label = "Transfer Antar Dompet",
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            FeatureTile(
                iconRes = R.drawable.ic_feature_pln,
                label = "PLN",
                comingSoon = true,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
        }
    }
}

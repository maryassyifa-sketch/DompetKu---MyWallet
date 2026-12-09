package id.dompetku.dompetku.feature.transactions

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
import id.dompetku.dompetku.core.theme.PlusJakartaSans
import id.dompetku.dompetku.core.theme.StaggeredEntrance
import id.dompetku.dompetku.core.theme.dompetkuAmbientBackground
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.theme.subtleCardShadow
import id.dompetku.dompetku.core.theme.subtleDotPattern
import id.dompetku.dompetku.core.theme.verticalRotatedWordmark
import id.dompetku.dompetku.core.ui.ComingSoonBottomSheet
import id.dompetku.dompetku.core.ui.ComingSoonMicroBadge
import id.dompetku.dompetku.core.ui.ErrorBanner
import id.dompetku.dompetku.core.ui.ErrorStateCard
import id.dompetku.dompetku.core.ui.FeatureTile
import id.dompetku.dompetku.core.ui.HideBalanceText
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.MoreFeaturesBottomSheet
import id.dompetku.dompetku.core.ui.PocketAvatar
import id.dompetku.dompetku.core.ui.SectionHeader
import id.dompetku.dompetku.core.ui.TabScreenHeader
import id.dompetku.dompetku.core.ui.TabScreenState
import id.dompetku.dompetku.core.ui.TransactionPillButton
import id.dompetku.dompetku.data.model.Pocket

/**
 * Ringkasan kartu untuk blok "Kartu Dompetku" pada layar Transaksi.
 */
data class FeaturedCardSummary(
    val holderName: String,
    val last4: String? = null,
    val theme: String = "cream",
    val pocket: Pocket? = null,
)

private data class TrxComingSoonPayload(
    val title: String,
    val description: String,
    @param:DrawableRes val iconRes: Int,
    val isReports: Boolean = false,
)

/**
 * Layar Tab 3: Transaksi penuh sesuai referensi Transaksi.jpeg & ARSITEKTUR.md bagian 5 (M6b):
 * - Header "Transaksi" + ikon riwayat transaksi kanan atas.
 * - Subjudul "Transfer & Bayar" + grid fitur 4x2 (Transfer Antar Dompet, Catat Pemasukan,
 *   Catat Pengeluaran, Laporan [sementara Segera hadir hingga M8], serta 4 item Segera hadir:
 *   Topup Pulsa & Data, PLN, Internet & TV, Fitur Lainnya).
 * - Dua tombol pil besar: "Tagih Uang" & "Scan QRIS" bertanda "Segera hadir".
 * - Seksi "Kartu Dompetku" + "Lihat Semua" (garis bawah amber) + kartu ringkasan dengan saldo & mata.
 * - Seksi "Layanan Lainnya" menyediakan titik masuk "Kurs" bertanda "Segera hadir" (aktif di M10).
 */
@Composable
fun TransactionsScreen(
    modifier: Modifier = Modifier,
    state: TabScreenState = TabScreenState.Content,
    loadErrorMessage: String? = null,
    featuredCard: FeaturedCardSummary? = null,
    isCardsLoading: Boolean = false,
    cardsErrorMessage: String? = null,
    fallbackPrimaryPocket: Pocket? = null,
    hideBalance: Boolean = false,
    onToggleHideBalance: () -> Unit = {},
    onAddExpenseClick: () -> Unit = {},
    onAddIncomeClick: () -> Unit = {},
    onTransferClick: () -> Unit = {},
    onOpenHistoryClick: () -> Unit = {},
    onLinkProviderClick: () -> Unit = {},
    onSeeAllCardsClick: () -> Unit = {},
    onAddCardClick: () -> Unit = {},
    onOpenPocketClick: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onRetryCards: () -> Unit = onRetry,
) {
    var showMoreFeaturesSheet by remember { mutableStateOf(false) }
    var comingSoonPayload by remember { mutableStateOf<TrxComingSoonPayload?>(null) }

    val reportsTitle = stringResource(R.string.pockets_reports_coming_soon_title)
    val reportsDesc = stringResource(R.string.pockets_reports_coming_soon_body)
    val pulsaTitle = stringResource(R.string.trx_tile_pulsa)
    val pulsaDesc = stringResource(R.string.trx_coming_soon_pulsa_desc)
    val plnTitle = stringResource(R.string.trx_tile_pln)
    val plnDesc = stringResource(R.string.trx_coming_soon_pln_desc)
    val internetTitle = stringResource(R.string.trx_tile_internet)
    val internetDesc = stringResource(R.string.trx_coming_soon_internet_desc)
    val requestTitle = stringResource(R.string.trx_pill_request_money)
    val requestDesc = stringResource(R.string.trx_coming_soon_request_desc)
    val qrisTitle = stringResource(R.string.trx_pill_scan_qris)
    val qrisDesc = stringResource(R.string.trx_coming_soon_qris_desc)
    val kursTitle = stringResource(R.string.trx_coming_soon_kurs_title)
    val kursDesc = stringResource(R.string.trx_coming_soon_kurs_desc)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactWidth = maxWidth < 348.dp
        val gridGap = if (isCompactWidth) 8.dp else 10.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // 1. Header "Transaksi" + ikon dokumen riwayat
            TabScreenHeader(
                title = stringResource(R.string.title_transactions),
                actions = {
                    Box(
                        modifier = Modifier
                            .size(DompetkuDimens.IconButtonTouchTarget)
                            .clip(CircleShape)
                            .pressScaleClickable(
                                pressedScale = 0.9f,
                                role = Role.Button,
                                hapticFeedback = true,
                                onClick = onOpenHistoryClick,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_receipt_doc),
                            contentDescription = stringResource(R.string.trx_btn_history),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DompetkuDimens.ScreenPaddingH),
            ) {
                when (state) {
                    TabScreenState.Loading -> LoadingStateSkeleton()
                    is TabScreenState.Error -> ErrorStateCard(
                        message = state.message ?: stringResource(R.string.state_error_default),
                        onRetry = onRetry,
                    )

                    else -> {
                        if (loadErrorMessage != null) {
                            ErrorBanner(
                                message = loadErrorMessage,
                                modifier = Modifier
                                    .padding(bottom = 12.dp)
                                    .clip(DompetkuRadii.CardSmall)
                                    .pressScaleClickable(
                                        pressedScale = 0.98f,
                                        role = Role.Button,
                                        hapticFeedback = true,
                                        onClick = onRetry,
                                    ),
                            )
                        }

                        // 2. Subjudul "Transfer & Bayar" + Grid 4x2 (Transaksi.jpeg)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.trx_section_transfer_pay),
                            style = DompetkuTextStyles.SectionTitle,
                            color = DompetkuColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Baris 1 Grid 4x2
                        StaggeredEntrance(index = 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(gridGap),
                            ) {
                                FeatureTile(
                                    iconRes = R.drawable.ic_feature_transfer,
                                    label = stringResource(R.string.trx_tile_transfer),
                                    comingSoon = false,
                                    isCompactWidth = isCompactWidth,
                                    onClick = onTransferClick,
                                    modifier = Modifier.weight(1f),
                                )
                                FeatureTile(
                                    iconRes = R.drawable.ic_feature_income,
                                    label = stringResource(R.string.trx_tile_income),
                                    comingSoon = false,
                                    isCompactWidth = isCompactWidth,
                                    onClick = onAddIncomeClick,
                                    modifier = Modifier.weight(1f),
                                )
                                FeatureTile(
                                    iconRes = R.drawable.ic_feature_expense,
                                    label = stringResource(R.string.trx_tile_expense),
                                    comingSoon = false,
                                    isCompactWidth = isCompactWidth,
                                    onClick = onAddExpenseClick,
                                    modifier = Modifier.weight(1f),
                                )
                                FeatureTile(
                                    iconRes = R.drawable.ic_feature_report,
                                    label = stringResource(R.string.trx_tile_reports),
                                    comingSoon = true,
                                    isCompactWidth = isCompactWidth,
                                    onClick = {
                                        comingSoonPayload = TrxComingSoonPayload(
                                            title = reportsTitle,
                                            description = reportsDesc,
                                            iconRes = R.drawable.ic_feature_report,
                                            isReports = true,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(gridGap))

                        // Baris 2 Grid 4x2 (Luar MVP — Segera hadir)
                        StaggeredEntrance(index = 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(gridGap),
                            ) {
                                FeatureTile(
                                    iconRes = R.drawable.ic_feature_pulsa,
                                    label = pulsaTitle,
                                    comingSoon = true,
                                    isCompactWidth = isCompactWidth,
                                    onClick = {
                                        comingSoonPayload = TrxComingSoonPayload(
                                            title = pulsaTitle,
                                            description = pulsaDesc,
                                            iconRes = R.drawable.ic_feature_pulsa,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                FeatureTile(
                                    iconRes = R.drawable.ic_feature_pln,
                                    label = plnTitle,
                                    comingSoon = true,
                                    isCompactWidth = isCompactWidth,
                                    onClick = {
                                        comingSoonPayload = TrxComingSoonPayload(
                                            title = plnTitle,
                                            description = plnDesc,
                                            iconRes = R.drawable.ic_feature_pln,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                FeatureTile(
                                    iconRes = R.drawable.ic_feature_internet,
                                    label = internetTitle,
                                    comingSoon = true,
                                    isCompactWidth = isCompactWidth,
                                    onClick = {
                                        comingSoonPayload = TrxComingSoonPayload(
                                            title = internetTitle,
                                            description = internetDesc,
                                            iconRes = R.drawable.ic_feature_internet,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                FeatureTile(
                                    iconRes = R.drawable.ic_feature_more,
                                    label = stringResource(R.string.trx_tile_more),
                                    comingSoon = true,
                                    isCompactWidth = isCompactWidth,
                                    onClick = { showMoreFeaturesSheet = true },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 3. Dua Tombol Pil Besar: Tagih Uang & Scan QRIS (Transaksi.jpeg)
                        StaggeredEntrance(index = 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(gridGap),
                            ) {
                                TransactionPillButton(
                                    iconRes = R.drawable.ic_feature_request_money,
                                    label = requestTitle,
                                    comingSoon = true,
                                    isCompactWidth = isCompactWidth,
                                    onClick = {
                                        comingSoonPayload = TrxComingSoonPayload(
                                            title = requestTitle,
                                            description = requestDesc,
                                            iconRes = R.drawable.ic_feature_request_money,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                TransactionPillButton(
                                    iconRes = R.drawable.ic_feature_qris,
                                    label = qrisTitle,
                                    comingSoon = true,
                                    isCompactWidth = isCompactWidth,
                                    onClick = {
                                        comingSoonPayload = TrxComingSoonPayload(
                                            title = qrisTitle,
                                            description = qrisDesc,
                                            iconRes = R.drawable.ic_feature_qris,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(DompetkuDimens.SectionGap))

                        // 4. Seksi "Kartu Dompetku" + "Lihat Semua" (garis bawah amber)
                        StaggeredEntrance(index = 3) {
                            Column {
                                SectionHeader(
                                    title = stringResource(R.string.trx_section_cards),
                                    actionText = stringResource(R.string.action_see_all),
                                    onActionClick = onSeeAllCardsClick,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                TransactionsCardSummaryBlock(
                                    featuredCard = featuredCard,
                                    isCardsLoading = isCardsLoading,
                                    cardsErrorMessage = cardsErrorMessage,
                                    fallbackPrimaryPocket = fallbackPrimaryPocket,
                                    hideBalance = hideBalance,
                                    isCompactWidth = isCompactWidth,
                                    onToggleHideBalance = onToggleHideBalance,
                                    onCardClick = onSeeAllCardsClick,
                                    onCreateCardClick = onAddCardClick,
                                    onRetryCards = onRetryCards,
                                    onPocketPillClick = { pocketId -> onOpenPocketClick(pocketId) },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // 5. Seksi "Layanan Lainnya": Titik Masuk "Kurs" (Segera hadir, aktif M10)
                        StaggeredEntrance(index = 4) {
                            Column {
                                SectionHeader(
                                    title = stringResource(R.string.trx_section_other_services),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                KursEntryTileCard(
                                    onClick = {
                                        comingSoonPayload = TrxComingSoonPayload(
                                            title = kursTitle,
                                            description = kursDesc,
                                            iconRes = R.drawable.ic_feature_kurs,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SectionGap))
        }
    }

    if (showMoreFeaturesSheet) {
        MoreFeaturesBottomSheet(
            onDismiss = { showMoreFeaturesSheet = false },
            onTransferClick = onTransferClick,
            onAddIncomeClick = onAddIncomeClick,
            onAddExpenseClick = onAddExpenseClick,
            onHistoryClick = onOpenHistoryClick,
            onLinkProviderClick = onLinkProviderClick,
            onComingSoonItemClick = { title, desc, iconRes ->
                comingSoonPayload = TrxComingSoonPayload(
                    title = title,
                    description = desc,
                    iconRes = iconRes,
                )
            },
        )
    }

    comingSoonPayload?.let { payload ->
        ComingSoonBottomSheet(
            title = payload.title,
            description = payload.description,
            iconRes = payload.iconRes,
            onDismiss = { comingSoonPayload = null },
            secondaryActionLabel = if (payload.isReports) {
                stringResource(R.string.pockets_reports_open_history)
            } else {
                null
            },
            onSecondaryAction = if (payload.isReports) {
                onOpenHistoryClick
            } else {
                null
            },
        )
    }
}

@Composable
private fun TransactionsCardSummaryBlock(
    featuredCard: FeaturedCardSummary?,
    isCardsLoading: Boolean,
    cardsErrorMessage: String?,
    fallbackPrimaryPocket: Pocket?,
    hideBalance: Boolean,
    isCompactWidth: Boolean,
    onToggleHideBalance: () -> Unit,
    onCardClick: () -> Unit,
    onCreateCardClick: () -> Unit,
    onRetryCards: () -> Unit,
    onPocketPillClick: (String) -> Unit,
) {
    val activePocket = featuredCard?.pocket ?: fallbackPrimaryPocket

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .subtleCardShadow(shape = DompetkuRadii.CardMedium)
            .clip(DompetkuRadii.CardMedium)
            .background(DompetkuColors.Surface)
            .subtleDotPattern(columns = 5, rows = 3, alignEnd = true)
            .padding(DompetkuDimens.SpaceMd),
    ) {
        if (isCardsLoading && featuredCard == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 70.dp, height = 88.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DompetkuColors.ShimmerBase),
                )
                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceMd))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(18.dp)
                            .clip(DompetkuRadii.CardSmall)
                            .background(DompetkuColors.ShimmerBase),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp)
                            .clip(DompetkuRadii.CardSmall)
                            .background(DompetkuColors.ShimmerBase),
                    )
                }
            }
        } else if (cardsErrorMessage != null && featuredCard == null) {
            ErrorStateCard(
                message = cardsErrorMessage,
                onRetry = onRetryCards,
            )
        } else if (featuredCard != null) {
            if (cardsErrorMessage != null) {
                ErrorBanner(
                    message = cardsErrorMessage,
                    modifier = Modifier
                        .padding(bottom = DompetkuDimens.SpaceSm)
                        .clip(DompetkuRadii.CardSmall)
                        .pressScaleClickable(
                            pressedScale = 0.98f,
                            role = Role.Button,
                            hapticFeedback = true,
                            onClick = onRetryCards,
                        ),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DompetkuRadii.CardSmall)
                    .pressScaleClickable(
                        pressedScale = 0.98f,
                        role = Role.Button,
                        onClick = onCardClick,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniVirtualCardArtwork(theme = featuredCard.theme)

                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceMd))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = featuredCard.holderName,
                        style = DompetkuTextStyles.CardHeader,
                        color = DompetkuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .subtleCardShadow(shape = CircleShape)
                                .clip(CircleShape)
                                .background(DompetkuColors.Surface)
                                .border(1.dp, DompetkuColors.Divider, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_dompetku_logo),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (!featuredCard.last4.isNullOrBlank()) {
                                stringResource(R.string.trx_card_masked_last4, featuredCard.last4)
                            } else {
                                stringResource(R.string.trx_card_virtual_label)
                            },
                            style = DompetkuTextStyles.InputBody,
                            color = DompetkuColors.TextMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else {
            // Belum ada kartu tersimpan: tetap tampilkan mini-kartu bergaya referensi + ajakan buat kartu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniVirtualCardArtwork(theme = "cream")

                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceMd))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.trx_card_empty_title),
                        style = DompetkuTextStyles.CardHeader,
                        color = DompetkuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.trx_card_empty_subtitle),
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = DompetkuColors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(DompetkuRadii.Pill)
                            .background(DompetkuColors.Primary)
                            .pressScaleClickable(
                                role = Role.Button,
                                hapticFeedback = true,
                                onClick = onCreateCardClick,
                            )
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.trx_card_empty_cta),
                            style = DompetkuTextStyles.PillLabel,
                            color = DompetkuColors.OnPrimaryDark,
                        )
                    }
                }
            }
        }

        if (activePocket != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(DompetkuRadii.Pill)
                    .background(DompetkuColors.SurfaceInput)
                    .pressScaleClickable(
                        pressedScale = 0.985f,
                        role = Role.Button,
                        onClick = { onPocketPillClick(activePocket.id) },
                    )
                    .padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PocketAvatar(
                    pocket = activePocket,
                    size = if (isCompactWidth) 24.dp else 28.dp,
                )
                Spacer(modifier = Modifier.width(if (isCompactWidth) 8.dp else 10.dp))
                Text(
                    text = activePocket.name,
                    style = DompetkuTextStyles.InputBody.copy(
                        fontSize = if (isCompactWidth) 13.sp else 14.5.sp,
                    ),
                    color = DompetkuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                HideBalanceText(
                    amount = activePocket.balance,
                    hidden = hideBalance,
                    style = DompetkuTextStyles.PocketBalance.copy(
                        fontSize = if (isCompactWidth) 13.sp else 14.sp,
                    ),
                    color = DompetkuColors.TextHeading,
                    showEyeToggle = true,
                    onToggleHidden = onToggleHideBalance,
                    eyeIconSize = if (isCompactWidth) 19.dp else 22.dp,
                )
            }
        }
    }
}

@Composable
private fun MiniVirtualCardArtwork(
    theme: String,
    modifier: Modifier = Modifier,
) {
    val gradient = when (theme) {
        "yellow" -> Brush.linearGradient(
            listOf(DompetkuColors.CardYellowStart, DompetkuColors.CardYellowEnd),
        )
        "dark" -> Brush.linearGradient(
            listOf(DompetkuColors.CardDark, DompetkuColors.CardDarkEnd),
        )
        else -> Brush.linearGradient(
            listOf(DompetkuColors.CardCreamStart, DompetkuColors.CardCreamEnd),
        )
    }
    val borderColor = when (theme) {
        "yellow" -> DompetkuColors.CardYellowBorder
        "dark" -> DompetkuColors.CardDarkBorder
        else -> DompetkuColors.CardCreamBorder
    }
    val wordmarkColor = when (theme) {
        "yellow" -> DompetkuColors.OnPrimaryDark.copy(alpha = 0.85f)
        "dark" -> DompetkuColors.Primary
        else -> DompetkuColors.PrimaryVibrant
    }

    Box(
        modifier = modifier
            .size(width = 70.dp, height = 88.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(gradient)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = wordmarkColor.copy(alpha = 0.14f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.86f, size.height * 0.18f),
            )
        }
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        Text(
            text = stringResource(R.string.app_name),
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (12.5f / fontScale.coerceAtMost(1.3f)).sp,
            color = wordmarkColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.verticalRotatedWordmark(),
        )
    }
}

@Composable
private fun KursEntryTileCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardGradient = Brush.linearGradient(
        colors = listOf(
            DompetkuColors.Surface,
            DompetkuColors.CardCreamStart,
        ),
        start = Offset.Zero,
        end = Offset(800f, 160f),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(cardGradient)
            .border(1.dp, DompetkuColors.CardCreamBorder, DompetkuRadii.CardSmall)
            .subtleDotPattern(columns = 5, rows = 3, alignEnd = true)
            .pressScaleClickable(
                pressedScale = 0.97f,
                role = Role.Button,
                hapticFeedback = true,
                onClick = onClick,
            )
            .padding(DompetkuDimens.SpaceMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(DompetkuRadii.CardSmall)
                .background(DompetkuColors.AmberSurfaceSoft),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_feature_kurs),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.trx_tile_kurs_title),
                    style = DompetkuTextStyles.CardHeader,
                    color = DompetkuColors.TextHeading,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                ComingSoonMicroBadge()
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.trx_tile_kurs_subtitle),
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))

        Image(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun sampleFeaturedCard(): FeaturedCardSummary = FeaturedCardSummary(
    holderName = "Muhammad Arya Syifa",
    last4 = "1697",
    theme = "cream",
    pocket = Pocket(
        id = "main",
        name = "Dompet Utama",
        type = Pocket.TYPE_MAIN,
        balance = 1_250_000L,
        iconKey = Pocket.ICON_KEY_MAIN,
        primary = true,
    ),
)

@Preview(showBackground = true, widthDp = 320, heightDp = 720)
@Composable
private fun TransactionsScreenPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .dompetkuAmbientBackground(),
        ) {
            TransactionsScreen(featuredCard = sampleFeaturedCard())
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun TransactionsScreenPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .dompetkuAmbientBackground(),
        ) {
            TransactionsScreen(featuredCard = sampleFeaturedCard())
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun TransactionsScreenPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .dompetkuAmbientBackground(),
        ) {
            TransactionsScreen(featuredCard = sampleFeaturedCard())
        }
    }
}

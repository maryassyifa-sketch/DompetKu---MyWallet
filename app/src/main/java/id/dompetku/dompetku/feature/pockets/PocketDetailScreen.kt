package id.dompetku.dompetku.feature.pockets

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.amberHeaderGlow
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.ui.EmptyState
import id.dompetku.dompetku.core.ui.ErrorStateCard
import id.dompetku.dompetku.core.ui.HideBalanceText
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.PocketAvatar
import id.dompetku.dompetku.core.ui.SectionHeader
import id.dompetku.dompetku.data.model.Pocket

data class PocketDetailTransactionPreviewItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val formattedAmount: String,
    val isPositive: Boolean,
    val isNeutral: Boolean,
    val relativeTime: String,
    @param:DrawableRes val iconRes: Int,
)

/**
 * Layar Detail Dompet (`pockets/{id}`):
 * - Kartu hero saldo dengan HideBalanceText, ikon dompet, mode manual, dan tombol mata.
 * - 3 aksi cepat: Pemasukan, Pengeluaran, Transfer.
 * - Menu titik tiga: Ubah Dompet & Arsipkan Dompet (dilindungi dialog konfirmasi).
 * - Daftar transaksi terbaru khusus dompet ini.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketDetailScreen(
    pocketId: String,
    uiState: PocketsUiState,
    transactions: List<PocketDetailTransactionPreviewItem>,
    isLoadingTransactions: Boolean,
    onBackClick: () -> Unit,
    onToggleHideBalance: () -> Unit,
    onEditPocketClick: (String) -> Unit,
    onArchivePocketConfirmed: (Pocket) -> Unit,
    onAddIncomeClick: (String) -> Unit,
    onAddExpenseClick: (String) -> Unit,
    onTransferClick: (String) -> Unit,
    onSeeAllHistoryClick: (String) -> Unit,
    onTransactionClick: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pocket = remember(pocketId, uiState.activePockets, uiState.archivedPockets) {
        uiState.findPocketById(pocketId)
    }

    var showMenuSheet by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .amberHeaderGlow(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DompetkuDimens.SpaceXs, vertical = DompetkuDimens.SpaceXs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(DompetkuDimens.IconButtonTouchTarget)
                        .clip(CircleShape)
                        .pressScaleClickable(role = Role.Button, onClick = onBackClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.cd_back),
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXxs))

                Text(
                    text = pocket?.name ?: stringResource(R.string.pocket_detail_title),
                    style = DompetkuTextStyles.SectionTitle,
                    color = DompetkuColors.TextHeading,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (pocket != null) {
                    Box(
                        modifier = Modifier
                            .size(DompetkuDimens.IconButtonTouchTarget)
                            .clip(CircleShape)
                            .pressScaleClickable(
                                role = Role.Button,
                                onClick = { showMenuSheet = true },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_more_dots),
                            contentDescription = stringResource(R.string.cd_more_options),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            when {
                uiState.isLoading && pocket == null -> {
                    Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                        LoadingStateSkeleton()
                    }
                }

                uiState.errorMessageRes != null && pocket == null -> {
                    Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                        ErrorStateCard(
                            message = stringResource(uiState.errorMessageRes),
                            onRetry = onRetry,
                        )
                    }
                }

                pocket == null -> {
                    Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                        EmptyState(
                            title = stringResource(R.string.pocket_detail_not_found_title),
                            subtitle = stringResource(R.string.pocket_detail_not_found_subtitle),
                            actionLabel = stringResource(R.string.cd_back),
                            onActionClick = onBackClick,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            horizontal = DompetkuDimens.ScreenPaddingH,
                            vertical = DompetkuDimens.SpaceSm,
                        ),
                        verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceMd),
                    ) {
                        // Kartu Hero Dompet
                        item(key = "hero_card") {
                            val cardBg = if (pocket.primary) DompetkuColors.SurfaceCream else DompetkuColors.Surface
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .softCardShadow(shape = DompetkuRadii.CardLarge)
                                    .clip(DompetkuRadii.CardLarge)
                                    .background(cardBg)
                                    .padding(DompetkuDimens.SpaceLg),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PocketAvatar(pocket = pocket, size = 56.dp)
                                    Spacer(modifier = Modifier.width(DompetkuDimens.SpaceMd))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pocket.name,
                                            style = DompetkuTextStyles.SectionTitle,
                                            color = DompetkuColors.TextHeading,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(DompetkuRadii.Pill)
                                                    .background(DompetkuColors.AmberSurfaceSoft)
                                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.pocket_subtitle_manual),
                                                    style = DompetkuTextStyles.BadgeMicro,
                                                    color = DompetkuColors.OnPrimaryDark,
                                                )
                                            }
                                            if (!pocket.accountLabel.isNullOrBlank()) {
                                                Text(
                                                    text = pocket.accountLabel,
                                                    style = DompetkuTextStyles.PocketSubtitle,
                                                    color = DompetkuColors.TextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

                                Text(
                                    text = stringResource(R.string.pocket_detail_balance_label),
                                    style = DompetkuTextStyles.PocketSubtitle,
                                    color = DompetkuColors.TextMuted,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                HideBalanceText(
                                    amount = pocket.balance,
                                    hidden = uiState.hideBalance,
                                    style = DompetkuTextStyles.HeroBalance,
                                    color = DompetkuColors.TextHeading,
                                    showEyeToggle = true,
                                    onToggleHidden = onToggleHideBalance,
                                    eyeIconSize = 24.dp,
                                )
                            }
                        }

                        // 3 Tombol Aksi Cepat (Pemasukan, Pengeluaran, Transfer)
                        item(key = "quick_actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceSm),
                            ) {
                                QuickDetailActionButton(
                                    iconRes = R.drawable.ic_income_arrow,
                                    label = stringResource(R.string.pocket_detail_action_income),
                                    tintBg = DompetkuColors.IncomeContainer,
                                    onClick = { onAddIncomeClick(pocket.id) },
                                    modifier = Modifier.weight(1f),
                                )
                                QuickDetailActionButton(
                                    iconRes = R.drawable.ic_expense_arrow,
                                    label = stringResource(R.string.pocket_detail_action_expense),
                                    tintBg = DompetkuColors.ExpenseContainer,
                                    onClick = { onAddExpenseClick(pocket.id) },
                                    modifier = Modifier.weight(1f),
                                )
                                QuickDetailActionButton(
                                    iconRes = R.drawable.ic_transfer_arrows,
                                    label = stringResource(R.string.pocket_detail_action_transfer),
                                    tintBg = DompetkuColors.AmberSurfaceSoft,
                                    onClick = { onTransferClick(pocket.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // Header Riwayat Dompet
                        item(key = "history_header") {
                            SectionHeader(
                                title = stringResource(R.string.pocket_detail_history_title),
                                actionText = if (transactions.isNotEmpty()) {
                                    stringResource(R.string.action_see_all)
                                } else {
                                    null
                                },
                                onActionClick = { onSeeAllHistoryClick(pocket.id) },
                            )
                        }

                        if (isLoadingTransactions) {
                            item(key = "tx_loading") {
                                LoadingStateSkeleton()
                            }
                        } else if (transactions.isEmpty()) {
                            item(key = "tx_empty") {
                                EmptyState(
                                    title = stringResource(R.string.pocket_detail_empty_tx_title),
                                    subtitle = stringResource(R.string.pocket_detail_empty_tx_subtitle),
                                )
                            }
                        } else {
                            items(
                                items = transactions,
                                key = { it.id },
                            ) { tx ->
                                PocketDetailTxCard(
                                    item = tx,
                                    onClick = { onTransactionClick(tx.id) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }

                        item(key = "bottom_spacer") {
                            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
                        }
                    }
                }
            }
        }
    }

    if (showMenuSheet && pocket != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMenuSheet = false },
            sheetState = sheetState,
            containerColor = DompetkuColors.Surface,
            shape = DompetkuRadii.BottomSheetTop,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = DompetkuDimens.SpaceLg, vertical = DompetkuDimens.SpaceSm),
            ) {
                Text(
                    text = pocket.name,
                    style = DompetkuTextStyles.SectionTitle,
                    color = DompetkuColors.TextHeading,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            showMenuSheet = false
                            onEditPocketClick(pocket.id)
                        }
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_edit),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(DompetkuDimens.SpaceMd))
                    Text(
                        text = stringResource(R.string.pocket_detail_menu_edit),
                        style = DompetkuTextStyles.InputBody,
                        color = DompetkuColors.TextPrimary,
                    )
                }

                HorizontalDivider(color = DompetkuColors.Divider)

                if (pocket.primary) {
                    Text(
                        text = stringResource(R.string.pocket_detail_primary_archive_note),
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = DompetkuColors.TextSecondary,
                        modifier = Modifier.padding(vertical = 14.dp),
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) {
                                showMenuSheet = false
                                showArchiveDialog = true
                            }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_archive),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceMd))
                        Text(
                            text = stringResource(R.string.pocket_detail_menu_archive),
                            style = DompetkuTextStyles.InputBody,
                            color = DompetkuColors.Expense,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
            }
        }
    }

    if (showArchiveDialog && pocket != null) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            containerColor = DompetkuColors.Surface,
            title = {
                Text(
                    text = stringResource(R.string.pocket_detail_archive_dialog_title),
                    style = DompetkuTextStyles.SectionTitle,
                    color = DompetkuColors.TextHeading,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.pocket_detail_archive_dialog_body, pocket.name),
                    style = DompetkuTextStyles.PocketSubtitle,
                    color = DompetkuColors.TextMuted,
                )
            },
            dismissButton = {
                TextButton(onClick = { showArchiveDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = DompetkuTextStyles.ActionLink,
                        color = DompetkuColors.TextMuted,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showArchiveDialog = false
                        onArchivePocketConfirmed(pocket)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.pocket_detail_archive_confirm),
                        style = DompetkuTextStyles.ActionLink,
                        color = DompetkuColors.Expense,
                    )
                }
            },
        )
    }
}

@Composable
private fun QuickDetailActionButton(
    @DrawableRes iconRes: Int,
    label: String,
    tintBg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .softCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(role = Role.Button, onClick = onClick)
            .padding(vertical = DompetkuDimens.SpaceSm, horizontal = DompetkuDimens.SpaceXs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tintBg),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = DompetkuTextStyles.TileLabel,
            color = DompetkuColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PocketDetailTxCard(
    item: PocketDetailTransactionPreviewItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(shape = DompetkuRadii.CardSmall, elevation = DompetkuDimens.CardShadowSubtleElevation)
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(role = Role.Button, onClick = onClick)
            .padding(DompetkuDimens.SpaceMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    when {
                        item.isNeutral -> DompetkuColors.AmberSurfaceSoft
                        item.isPositive -> DompetkuColors.IncomeContainer
                        else -> DompetkuColors.ExpenseContainer
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = item.iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = DompetkuTextStyles.PocketBalance,
                color = DompetkuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.subtitle,
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = item.formattedAmount,
                style = DompetkuTextStyles.PocketBalance,
                color = when {
                    item.isNeutral -> DompetkuColors.TextPrimary
                    item.isPositive -> DompetkuColors.Income
                    else -> DompetkuColors.Expense
                },
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.relativeTime,
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextSecondary,
                maxLines = 1,
            )
        }
    }
}

private fun sampleDetailUiState() = PocketsUiState(
    isLoading = false,
    activePockets = listOf(
        Pocket(
            id = "sav1",
            name = "Tabungan Liburan",
            type = Pocket.TYPE_SAVINGS,
            accountLabel = "Target 2027",
            balance = 2_450_000L,
            iconKey = "ic_pocket_savings",
        ),
    ),
)

@Preview(showBackground = true, widthDp = 320, heightDp = 680)
@Composable
private fun PocketDetailPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        PocketDetailScreen(
            pocketId = "sav1",
            uiState = sampleDetailUiState(),
            transactions = emptyList(),
            isLoadingTransactions = false,
            onBackClick = {},
            onToggleHideBalance = {},
            onEditPocketClick = {},
            onArchivePocketConfirmed = {},
            onAddIncomeClick = {},
            onAddExpenseClick = {},
            onTransferClick = {},
            onSeeAllHistoryClick = {},
            onTransactionClick = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PocketDetailPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        PocketDetailScreen(
            pocketId = "sav1",
            uiState = sampleDetailUiState(),
            transactions = emptyList(),
            isLoadingTransactions = false,
            onBackClick = {},
            onToggleHideBalance = {},
            onEditPocketClick = {},
            onArchivePocketConfirmed = {},
            onAddIncomeClick = {},
            onAddExpenseClick = {},
            onTransferClick = {},
            onSeeAllHistoryClick = {},
            onTransactionClick = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun PocketDetailPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        PocketDetailScreen(
            pocketId = "sav1",
            uiState = sampleDetailUiState(),
            transactions = emptyList(),
            isLoadingTransactions = false,
            onBackClick = {},
            onToggleHideBalance = {},
            onEditPocketClick = {},
            onArchivePocketConfirmed = {},
            onAddIncomeClick = {},
            onAddExpenseClick = {},
            onTransferClick = {},
            onSeeAllHistoryClick = {},
            onTransactionClick = {},
            onRetry = {},
        )
    }
}

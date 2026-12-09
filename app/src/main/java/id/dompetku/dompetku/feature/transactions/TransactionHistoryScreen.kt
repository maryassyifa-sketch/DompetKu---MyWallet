package id.dompetku.dompetku.feature.transactions

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.LocalReduceMotion
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.ui.EmptyState
import id.dompetku.dompetku.core.ui.ErrorStateCard
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.PocketAvatar
import id.dompetku.dompetku.core.ui.PrimaryButton
import id.dompetku.dompetku.core.ui.TransactionRow
import id.dompetku.dompetku.core.util.DateFormat
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.data.Categories
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry

/**
 * Layar Riwayat Transaksi (`transactions/history?pocketId={pocketId}`) dengan pencarian,
 * filter tipe (Semua/Pemasukan/Pengeluaran/Transfer), filter dompet, ringkasan Masuk/Keluar,
 * pengelompokan tanggal, animasi `animateItem()`, dan bottom sheet detail transaksi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(
    initialPocketId: String?,
    uiState: TransactionsUiState,
    onBackClick: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onTypeFilterSelected: (HistoryTypeFilter) -> Unit,
    onPocketFilterSelected: (String?) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPocketFilterSheet by remember { mutableStateOf(false) }
    var selectedDetailTx by remember { mutableStateOf<TransactionEntry?>(null) }

    LaunchedEffect(initialPocketId) {
        onPocketFilterSelected(initialPocketId?.takeIf { it.isNotBlank() })
    }

    val selectedPocketName = uiState.selectedPocketFilterId?.let { uiState.allPocketsMap[it]?.name }
    val groupedByDate = remember(uiState.filteredHistory) {
        uiState.filteredHistory.groupBy { DateFormat.formatDateGroupKey(it.occurredAt) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Bar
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
                text = stringResource(R.string.trx_history_title),
                style = DompetkuTextStyles.SectionTitle,
                color = DompetkuColors.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Kolom Cari
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DompetkuDimens.ScreenPaddingH)
                .heightIn(min = DompetkuDimens.SearchBarHeight)
                .clip(DompetkuRadii.SearchField)
                .background(DompetkuColors.SurfaceInput)
                .padding(horizontal = DompetkuDimens.SpaceSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_search),
                contentDescription = stringResource(R.string.cd_search),
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
            BasicTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChanged,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = DompetkuTextStyles.InputBody.copy(color = DompetkuColors.TextPrimary),
                cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (uiState.searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.trx_history_search_hint),
                                style = DompetkuTextStyles.InputBody,
                                color = DompetkuColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
            if (uiState.searchQuery.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onSearchQueryChanged("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = stringResource(R.string.cd_clear_search),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))

        // Filter Tipe + Filter Dompet
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = DompetkuDimens.ScreenPaddingH),
            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Chip Pemilih Dompet
            Box(
                modifier = Modifier
                    .heightIn(min = DompetkuDimens.FilterChipHeight)
                    .clip(DompetkuRadii.Pill)
                    .background(
                        if (selectedPocketName != null) DompetkuColors.AmberSurfaceSoft else DompetkuColors.Surface,
                    )
                    .border(
                        width = DompetkuDimens.BorderWidthThin,
                        color = if (selectedPocketName != null) DompetkuColors.Primary else DompetkuColors.BorderSubtle,
                        shape = DompetkuRadii.Pill,
                    )
                    .pressScaleClickable(
                        role = Role.Button,
                        onClick = { showPocketFilterSheet = true },
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${selectedPocketName ?: stringResource(R.string.trx_history_filter_all_pockets)} ▾",
                    style = DompetkuTextStyles.PillLabel,
                    color = DompetkuColors.TextPrimary,
                    maxLines = 1,
                )
            }

            listOf(
                HistoryTypeFilter.ALL to R.string.trx_history_filter_all,
                HistoryTypeFilter.INCOME to R.string.trx_type_income,
                HistoryTypeFilter.EXPENSE to R.string.trx_type_expense,
                HistoryTypeFilter.TRANSFER to R.string.trx_type_transfer,
            ).forEach { (filter, labelRes) ->
                val selected = uiState.selectedTypeFilter == filter
                val reduceMotion = LocalReduceMotion.current
                val bg by animateColorAsState(
                    targetValue = if (selected) DompetkuColors.SurfaceInput else Color.Transparent,
                    animationSpec = tween(if (reduceMotion) 0 else 160),
                    label = "history_filter_bg_${filter.name}",
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = DompetkuDimens.FilterChipHeight)
                        .clip(DompetkuRadii.Pill)
                        .background(bg)
                        .pressScaleClickable(role = Role.Tab, onClick = { onTypeFilterSelected(filter) })
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = DompetkuTextStyles.InputBody.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) DompetkuColors.TextHeading else DompetkuColors.TextSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))

        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.padding(horizontal = DompetkuDimens.ScreenPaddingH)) {
                    LoadingStateSkeleton()
                }
            }

            uiState.loadErrorRes != null && uiState.transactions.isEmpty() -> {
                Box(modifier = Modifier.padding(horizontal = DompetkuDimens.ScreenPaddingH)) {
                    ErrorStateCard(
                        message = stringResource(uiState.loadErrorRes),
                        onRetry = onRetry,
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = DompetkuDimens.ScreenPaddingH,
                        vertical = DompetkuDimens.SpaceXs,
                    ),
                    verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                ) {
                    // Strip Ringkasan Masuk & Keluar
                    item(key = "summary_strip") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .softCardShadow(shape = DompetkuRadii.CardSmall)
                                .clip(DompetkuRadii.CardSmall)
                                .background(DompetkuColors.Surface)
                                .padding(DompetkuDimens.SpaceMd),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.trx_history_summary_in),
                                    style = DompetkuTextStyles.PocketSubtitle,
                                    color = DompetkuColors.TextSecondary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = RupiahFormat.formatSigned(uiState.filteredTotalIncome, isPositive = true),
                                    style = DompetkuTextStyles.PocketBalance,
                                    color = DompetkuColors.Income,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End,
                            ) {
                                Text(
                                    text = stringResource(R.string.trx_history_summary_out),
                                    style = DompetkuTextStyles.PocketSubtitle,
                                    color = DompetkuColors.TextSecondary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = RupiahFormat.formatSigned(uiState.filteredTotalExpense, isPositive = false),
                                    style = DompetkuTextStyles.PocketBalance,
                                    color = DompetkuColors.Expense,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (uiState.filteredHistory.isEmpty()) {
                        item(key = "history_empty") {
                            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                            EmptyState(
                                title = stringResource(R.string.trx_history_empty_title),
                                subtitle = stringResource(R.string.trx_history_empty_subtitle),
                            )
                        }
                    } else {
                        groupedByDate.forEach { (dateKey, dayTransactions) ->
                            item(key = "header_$dateKey") {
                                Text(
                                    text = DateFormat.formatDateGroupHeader(dayTransactions.first().occurredAt),
                                    style = DompetkuTextStyles.PillLabel,
                                    color = DompetkuColors.TextMuted,
                                    modifier = Modifier.padding(top = DompetkuDimens.SpaceSm, bottom = 2.dp),
                                )
                            }
                            items(
                                items = dayTransactions,
                                key = { it.id },
                            ) { tx ->
                                TransactionRow(
                                    transaction = tx,
                                    pocketNames = uiState.pocketNamesMap,
                                    perspectivePocketId = uiState.selectedPocketFilterId,
                                    onClick = { selectedDetailTx = tx },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }

                    item(key = "history_bottom_space") {
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
                    }
                }
            }
        }
    }

    // Bottom Sheet Filter Dompet
    if (showPocketFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPocketFilterSheet = false },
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
                    text = stringResource(R.string.trx_select_pocket_sheet_title),
                    style = DompetkuTextStyles.SectionTitle,
                    color = DompetkuColors.TextHeading,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DompetkuRadii.CardSmall)
                        .background(
                            if (uiState.selectedPocketFilterId == null) DompetkuColors.AmberSurfaceSoft else DompetkuColors.Background,
                        )
                        .clickable(role = Role.RadioButton) {
                            onPocketFilterSelected(null)
                            showPocketFilterSheet = false
                        }
                        .padding(DompetkuDimens.SpaceMd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.trx_history_filter_all_pockets),
                        style = DompetkuTextStyles.PocketBalance,
                        color = DompetkuColors.TextHeading,
                    )
                }

                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                ) {
                    items(uiState.allPocketsMap.values.toList(), key = { it.id }) { pocket ->
                        val isSelected = uiState.selectedPocketFilterId == pocket.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DompetkuRadii.CardSmall)
                                .background(
                                    if (isSelected) DompetkuColors.AmberSurfaceSoft else DompetkuColors.Background,
                                )
                                .clickable(role = Role.RadioButton) {
                                    onPocketFilterSelected(pocket.id)
                                    showPocketFilterSheet = false
                                }
                                .padding(DompetkuDimens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PocketAvatar(pocket = pocket, size = 36.dp)
                            Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                            Text(
                                text = pocket.name,
                                style = DompetkuTextStyles.PocketBalance,
                                color = DompetkuColors.TextHeading,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            }
        }
    }

    // Bottom Sheet Detail Transaksi
    selectedDetailTx?.let { tx ->
        TransactionDetailBottomSheet(
            transaction = tx,
            pocketNames = uiState.pocketNamesMap,
            onDismiss = { selectedDetailTx = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailBottomSheet(
    transaction: TransactionEntry,
    pocketNames: Map<String, String>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val category = Categories.findByKey(transaction.categoryKey)
    val sourceName = pocketNames[transaction.pocketId] ?: stringResource(R.string.summary_label_pocket)
    val destName = transaction.toPocketId?.let { pocketNames[it] }

    val receiptHeading = when (transaction.type) {
        TransactionEntry.TYPE_TRANSFER -> if (destName != null) {
            stringResource(R.string.trx_transfer_row_title, destName)
        } else {
            stringResource(R.string.trx_type_transfer)
        }
        else -> transaction.note?.takeIf { it.isNotBlank() }
            ?: category?.let { stringResource(it.labelRes) }
            ?: if (transaction.type == TransactionEntry.TYPE_INCOME) {
                stringResource(R.string.trx_type_income)
            } else {
                stringResource(R.string.trx_type_expense)
            }
    }
    val badgeInitials = receiptHeading
        .trim()
        .split(Regex("\\s+"))
        .map { token -> token.filter { it.isLetterOrDigit() } }
        .filter { it.isNotEmpty() }
        .let { words ->
            when {
                words.isEmpty() -> "DK"
                words.size == 1 -> words[0].take(2).uppercase()
                else -> "${words[0].first()}${words[1].first()}".uppercase()
            }
        }
    val shortTxId = transaction.id
        .uppercase()
        .takeIf { it.isNotBlank() }
        ?.let { if (it.length > 14) it.take(14) else it }
        ?: "DK-TRX"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DompetkuColors.Background,
        shape = DompetkuRadii.BottomSheetTop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = DompetkuDimens.SpaceMd, vertical = DompetkuDimens.SpaceXs),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DompetkuDimens.SpaceXxs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.trx_receipt_title),
                    style = DompetkuTextStyles.SectionTitle,
                    color = DompetkuColors.TextHeading,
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

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            // Kartu Struk Bergaya Referensi Rincian Transaksi (notched divider + dashed line)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .softCardShadow(shape = DompetkuRadii.CardLarge)
                    .clip(DompetkuRadii.CardLarge)
                    .background(DompetkuColors.Surface),
            ) {
                // Header struk: judul + sumber + lingkaran inisial amber
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = DompetkuDimens.SpaceLg,
                            end = DompetkuDimens.SpaceLg,
                            top = DompetkuDimens.SpaceLg,
                            bottom = DompetkuDimens.SpaceMd,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = receiptHeading,
                            style = DompetkuTextStyles.SectionTitle,
                            color = DompetkuColors.TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = sourceName.uppercase(),
                            style = DompetkuTextStyles.PocketSubtitle,
                            color = DompetkuColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(DompetkuColors.Primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = badgeInitials,
                            style = DompetkuTextStyles.CardHeader,
                            color = DompetkuColors.Surface,
                        )
                    }
                }

                // Garis putus-putus dengan lekukan tiket kiri-kanan (meniru struk referensi)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp),
                ) {
                    val midY = size.height / 2f
                    val notchRadius = 9.dp.toPx()
                    drawLine(
                        color = DompetkuColors.Divider,
                        start = Offset(notchRadius + 8.dp.toPx(), midY),
                        end = Offset(size.width - notchRadius - 8.dp.toPx(), midY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                    )
                    drawCircle(
                        color = DompetkuColors.Background,
                        radius = notchRadius,
                        center = Offset(0f, midY),
                    )
                    drawCircle(
                        color = DompetkuColors.Background,
                        radius = notchRadius,
                        center = Offset(size.width, midY),
                    )
                }

                // Isi struk: nominal besar + pasangan label-atas / nilai-bawah
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = DompetkuDimens.SpaceLg,
                            end = DompetkuDimens.SpaceLg,
                            top = DompetkuDimens.SpaceXs,
                            bottom = DompetkuDimens.SpaceLg,
                        ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = when (transaction.type) {
                            TransactionEntry.TYPE_INCOME -> RupiahFormat.formatSigned(transaction.amount, isPositive = true)
                            TransactionEntry.TYPE_EXPENSE -> RupiahFormat.formatSigned(transaction.amount, isPositive = false)
                            else -> RupiahFormat.format(transaction.amount)
                        },
                        style = DompetkuTextStyles.AuthTitle.copy(fontFeatureSettings = "tnum"),
                        color = when (transaction.type) {
                            TransactionEntry.TYPE_INCOME -> DompetkuColors.Income
                            TransactionEntry.TYPE_EXPENSE -> DompetkuColors.TextHeading
                            else -> DompetkuColors.TextHeading
                        },
                    )

                    ReceiptFieldRow(
                        label = stringResource(R.string.trx_receipt_id_label),
                        value = shortTxId,
                    )

                    if (transaction.type == TransactionEntry.TYPE_TRANSFER) {
                        ReceiptFieldRow(
                            label = stringResource(R.string.summary_label_from_pocket),
                            value = sourceName,
                        )
                        if (destName != null) {
                            ReceiptFieldRow(
                                label = stringResource(R.string.summary_label_to_pocket),
                                value = destName,
                            )
                        }
                    } else {
                        ReceiptFieldRow(
                            label = stringResource(R.string.summary_label_pocket),
                            value = sourceName,
                        )
                    }

                    ReceiptFieldRow(
                        label = stringResource(R.string.summary_label_date),
                        value = DateFormat.formatFullDateTime(transaction.occurredAt),
                    )

                    ReceiptFieldRow(
                        label = stringResource(R.string.trx_receipt_fee_label),
                        value = stringResource(R.string.trx_receipt_fee_free),
                    )

                    if (!transaction.note.isNullOrBlank()) {
                        ReceiptFieldRow(
                            label = stringResource(R.string.summary_label_note),
                            value = transaction.note,
                        )
                    }
                }
            }

            // Kartu kategori terpisah di bawah struk (meniru blok Kategori bawah pada struk referensi)
            if (category != null) {
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .softCardShadow(shape = DompetkuRadii.CardMedium)
                        .clip(DompetkuRadii.CardMedium)
                        .background(DompetkuColors.Surface)
                        .padding(horizontal = DompetkuDimens.SpaceLg, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.summary_label_category),
                        style = DompetkuTextStyles.InputBody,
                        color = DompetkuColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (transaction.type == TransactionEntry.TYPE_INCOME) {
                                        DompetkuColors.IncomeContainer
                                    } else {
                                        DompetkuColors.BadgeComingSoonBg
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = category.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
                        Text(
                            text = stringResource(category.labelRes),
                            style = DompetkuTextStyles.CardHeader,
                            color = DompetkuColors.TextHeading,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            PrimaryButton(
                text = stringResource(R.string.action_done),
                onClick = onDismiss,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
        }
    }
}

@Composable
private fun ReceiptFieldRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextSecondary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = DompetkuTextStyles.InputBody,
            color = DompetkuColors.TextHeading,
        )
    }
}

private fun sampleHistoryState(): TransactionsUiState {
    val main = Pocket(id = "main", name = "Dompet Utama", type = Pocket.TYPE_MAIN, balance = 350_000L, primary = true)
    return TransactionsUiState(
        isLoading = false,
        activePockets = listOf(main),
        allPocketsMap = mapOf("main" to main),
        transactions = listOf(
            TransactionEntry(
                id = "t1",
                type = TransactionEntry.TYPE_INCOME,
                amount = 500_000L,
                pocketId = "main",
                categoryKey = "gaji",
                note = "Freelance desain",
                occurredAt = Timestamp.now(),
            ),
            TransactionEntry(
                id = "t2",
                type = TransactionEntry.TYPE_EXPENSE,
                amount = 45_000L,
                pocketId = "main",
                categoryKey = "makan",
                note = "Makan siang",
                occurredAt = Timestamp.now(),
            ),
        ),
    )
}

@Preview(showBackground = true, widthDp = 320, heightDp = 680)
@Composable
private fun TransactionHistoryPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        TransactionHistoryScreen(
            initialPocketId = null,
            uiState = sampleHistoryState(),
            onBackClick = {},
            onSearchQueryChanged = {},
            onTypeFilterSelected = {},
            onPocketFilterSelected = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun TransactionHistoryPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        TransactionHistoryScreen(
            initialPocketId = null,
            uiState = sampleHistoryState(),
            onBackClick = {},
            onSearchQueryChanged = {},
            onTypeFilterSelected = {},
            onPocketFilterSelected = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun TransactionHistoryPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        TransactionHistoryScreen(
            initialPocketId = null,
            uiState = sampleHistoryState(),
            onBackClick = {},
            onSearchQueryChanged = {},
            onTypeFilterSelected = {},
            onPocketFilterSelected = {},
            onRetry = {},
        )
    }
}

package id.dompetku.dompetku.feature.pockets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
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
import id.dompetku.dompetku.core.theme.LocalReduceMotion
import id.dompetku.dompetku.core.theme.amberHeaderGlow
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.ui.ComingSoonBottomSheet
import id.dompetku.dompetku.core.ui.EmptyState
import id.dompetku.dompetku.core.ui.ErrorStateCard
import id.dompetku.dompetku.core.ui.HideBalanceText
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.PocketAvatar
import id.dompetku.dompetku.core.ui.PocketTile
import id.dompetku.dompetku.core.ui.PrimaryButton
import id.dompetku.dompetku.core.ui.SecondaryPillButton
import id.dompetku.dompetku.core.ui.TabScreenHeader
import id.dompetku.dompetku.core.ui.UnlinkedProviderTile
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.data.ProvidersCatalog
import id.dompetku.dompetku.data.model.Pocket
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Layar Tab Dompet meniru langsung referensi Dompet.jpeg (docs/DESIGN_SPEC.md bagian 5.2):
 * - Header "Dompet" + ikon ••• & ikon dokumen di atas gradien radial amber.
 * - Kolom cari "Cari Dompet" (#EFEFEF, r=10 dp).
 * - Baris chip filter "Semua" / "Dompet saya" / "Provider" + tombol "+" sticky kanan.
 * - Kartu "Aset Saya" dengan ikon "i" amber, nominal menghitung naik, dan ikon mata.
 * - Grid 2 kolom kartu Dompet (muncul bertahap + animateItem + efek tekan mengecil).
 * - Banner ungu #A605AD melayang di atas bottom bar dengan pil amber "Selengkapnya".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketsScreen(
    uiState: PocketsUiState,
    onSearchQueryChanged: (String) -> Unit,
    onFilterSelected: (PocketFilter) -> Unit,
    onToggleHideBalance: () -> Unit,
    onAddPocketClick: () -> Unit,
    onLinkProviderClick: () -> Unit,
    onLinkSpecificProviderClick: (String) -> Unit,
    onPocketClick: (String) -> Unit,
    onRestorePocket: (String) -> Unit,
    onOpenHistoryClick: () -> Unit,
    onRetry: () -> Unit,
    onConsumeArchivedNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMoreMenuSheet by remember { mutableStateOf(false) }
    var showArchivedSheet by remember { mutableStateOf(false) }
    var showAssetInfoSheet by remember { mutableStateOf(false) }
    var showBannerSheet by remember { mutableStateOf(false) }
    var showReportsComingSoonSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.action_undo)
    val archivedMsgTemplate = stringResource(R.string.pockets_archived_snackbar)
    val restoredMsgTemplate = stringResource(R.string.pockets_restored_snackbar)

    LaunchedEffect(uiState.archivedNotice?.eventId) {
        val notice = uiState.archivedNotice ?: return@LaunchedEffect
        onConsumeArchivedNotice()
        val result = snackbarHostState.showSnackbar(
            message = String.format(archivedMsgTemplate, notice.pocketName),
            actionLabel = undoLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            onRestorePocket(notice.pocketId)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Header "Dompet" + ikon ••• & ikon dokumen (Dompet.jpeg)
            TabScreenHeader(
                title = stringResource(R.string.title_pockets),
                actions = {
                    Box(
                        modifier = Modifier
                            .size(DompetkuDimens.IconButtonTouchTarget)
                            .clip(CircleShape)
                            .pressScaleClickable(
                                role = Role.Button,
                                onClick = { showMoreMenuSheet = true },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_more_dots),
                            contentDescription = stringResource(R.string.cd_more_options),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(DompetkuDimens.IconButtonTouchTarget)
                            .clip(CircleShape)
                            .pressScaleClickable(
                                role = Role.Button,
                                onClick = { showReportsComingSoonSheet = true },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_receipt_doc),
                            contentDescription = stringResource(R.string.cd_open_reports),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                },
            )

            // 2. Kolom Cari "Cari Dompet"
            PocketSearchBar(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChanged,
                modifier = Modifier.padding(horizontal = DompetkuDimens.ScreenPaddingH),
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            // 3. Baris Chip Filter + Tombol "+" sticky di kanan (Dompet.jpeg)
            PocketFilterRow(
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = onFilterSelected,
                onAddClick = onAddPocketClick,
                modifier = Modifier.padding(horizontal = DompetkuDimens.ScreenPaddingH),
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            // 4. Area Konten (Loading / Error / Aset Saya + Grid 2 Kolom)
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DompetkuDimens.ScreenPaddingH),
                    ) {
                        LoadingStateSkeleton()
                    }
                }

                uiState.errorMessageRes != null && uiState.activePockets.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DompetkuDimens.ScreenPaddingH),
                    ) {
                        ErrorStateCard(
                            message = stringResource(uiState.errorMessageRes),
                            onRetry = onRetry,
                        )
                    }
                }

                else -> {
                    val filtered = uiState.filteredPockets
                    val unlinkedSuggestion = uiState.suggestedUnlinkedProvider

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = DompetkuDimens.ScreenPaddingH,
                            end = DompetkuDimens.ScreenPaddingH,
                            top = 2.dp,
                            bottom = 86.dp, // ruang aman untuk banner ungu melayang
                        ),
                        horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.PocketGridGapH),
                        verticalArrangement = Arrangement.spacedBy(DompetkuDimens.PocketGridGapV),
                    ) {
                        // Kartu "Aset Saya" (span 2 kolom agar ikut menggulir rapi di layar pendek)
                        item(
                            key = "aset_saya_card",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            Column {
                                AsetSayaCard(
                                    totalAssets = uiState.totalAssets,
                                    hideBalance = uiState.hideBalance,
                                    onInfoClick = { showAssetInfoSheet = true },
                                    onToggleHideBalance = onToggleHideBalance,
                                )
                                // Jarak ekstra ke baris 1 grid (total 24 dp) meniru proporsi Dompet.jpeg
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        if (filtered.isEmpty() && unlinkedSuggestion == null) {
                            item(
                                key = "empty_pockets_state",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                val isProviderTab = uiState.selectedFilter == PocketFilter.PROVIDER &&
                                    uiState.searchQuery.isBlank()
                                EmptyState(
                                    title = stringResource(
                                        if (isProviderTab) {
                                            R.string.pockets_empty_provider_title
                                        } else {
                                            R.string.pockets_empty_search_title
                                        },
                                    ),
                                    subtitle = stringResource(
                                        if (isProviderTab) {
                                            R.string.pockets_empty_provider_subtitle
                                        } else {
                                            R.string.pockets_empty_search_subtitle
                                        },
                                    ),
                                    actionLabel = stringResource(
                                        if (isProviderTab) {
                                            R.string.pockets_menu_link
                                        } else {
                                            R.string.pockets_menu_create
                                        },
                                    ),
                                    onActionClick = if (isProviderTab) {
                                        onLinkProviderClick
                                    } else {
                                        onAddPocketClick
                                    },
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = filtered,
                                key = { _, pocket -> pocket.id },
                            ) { index, pocket ->
                                StaggeredGridReveal(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    PocketTile(
                                        pocket = pocket,
                                        hideBalance = uiState.hideBalance,
                                        onClick = { onPocketClick(pocket.id) },
                                    )
                                }
                            }

                            if (unlinkedSuggestion != null) {
                                item(key = "suggest_${unlinkedSuggestion.id}") {
                                    StaggeredGridReveal(
                                        index = filtered.size,
                                        modifier = Modifier.animateItem(),
                                    ) {
                                        UnlinkedProviderTile(
                                            provider = unlinkedSuggestion,
                                            onClick = { onLinkSpecificProviderClick(unlinkedSuggestion.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Banner Promo Ungu Melayang di atas Bottom Bar (identik posisi & proporsi Dompet.jpeg)
        if (!uiState.isLoading) {
            PocketsPromoBanner(
                onClick = { showBannerSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        horizontal = DompetkuDimens.ScreenPaddingH,
                        vertical = DompetkuDimens.SpaceXs,
                    ),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 76.dp, start = DompetkuDimens.ScreenPaddingH, end = DompetkuDimens.ScreenPaddingH),
        )
    }

    // --- Bottom Sheets (tidak ada tombol yang diam) ---

    if (showMoreMenuSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMoreMenuSheet = false },
            sheetState = sheetState,
            containerColor = DompetkuColors.Surface,
            shape = DompetkuRadii.BottomSheetTop,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = DompetkuDimens.SpaceLg,
                        vertical = DompetkuDimens.SpaceSm,
                    ),
            ) {
                Text(
                    text = stringResource(R.string.pockets_menu_title),
                    style = DompetkuTextStyles.SectionTitle,
                    color = DompetkuColors.TextHeading,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

                PocketMenuRow(
                    iconRes = R.drawable.ic_pocket_pay,
                    label = stringResource(R.string.pockets_menu_create),
                    onClick = {
                        showMoreMenuSheet = false
                        onAddPocketClick()
                    },
                )
                HorizontalDivider(color = DompetkuColors.Divider)
                PocketMenuRow(
                    iconRes = R.drawable.ic_pocket_savings,
                    label = stringResource(R.string.pockets_menu_link),
                    onClick = {
                        showMoreMenuSheet = false
                        onLinkProviderClick()
                    },
                )
                HorizontalDivider(color = DompetkuColors.Divider)
                PocketMenuRow(
                    iconRes = R.drawable.ic_archive,
                    label = stringResource(R.string.pockets_menu_archived, uiState.archivedPockets.size),
                    onClick = {
                        showMoreMenuSheet = false
                        showArchivedSheet = true
                    },
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
            }
        }
    }

    if (showArchivedSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showArchivedSheet = false },
            sheetState = sheetState,
            containerColor = DompetkuColors.Surface,
            shape = DompetkuRadii.BottomSheetTop,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = DompetkuDimens.SpaceLg,
                        vertical = DompetkuDimens.SpaceSm,
                    ),
            ) {
                Text(
                    text = stringResource(R.string.pockets_archived_title),
                    style = DompetkuTextStyles.SectionTitle,
                    color = DompetkuColors.TextHeading,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

                if (uiState.archivedPockets.isEmpty()) {
                    Text(
                        text = stringResource(R.string.pockets_archived_empty),
                        style = DompetkuTextStyles.InputBody,
                        color = DompetkuColors.TextMuted,
                        modifier = Modifier.padding(vertical = DompetkuDimens.SpaceLg),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceSm),
                    ) {
                        items(uiState.archivedPockets, key = { it.id }) { archived ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(DompetkuRadii.CardSmall)
                                    .background(DompetkuColors.Background)
                                    .padding(DompetkuDimens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PocketAvatar(pocket = archived, size = 40.dp)
                                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = archived.name,
                                        style = DompetkuTextStyles.PocketBalance,
                                        color = DompetkuColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = RupiahFormat.format(archived.balance),
                                        style = DompetkuTextStyles.PocketSubtitle,
                                        color = DompetkuColors.TextMuted,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(DompetkuRadii.Pill)
                                        .background(DompetkuColors.Primary)
                                        .pressScaleClickable(
                                            role = Role.Button,
                                            onClick = {
                                                onRestorePocket(archived.id)
                                                showArchivedSheet = false
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        String.format(restoredMsgTemplate, archived.name),
                                                    )
                                                }
                                            },
                                        )
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.pockets_restore_action),
                                        style = DompetkuTextStyles.PillLabel,
                                        color = DompetkuColors.OnPrimaryDark,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            }
        }
    }

    if (showAssetInfoSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAssetInfoSheet = false },
            sheetState = sheetState,
            containerColor = DompetkuColors.Surface,
            shape = DompetkuRadii.BottomSheetTop,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = DompetkuDimens.SpaceXl,
                        vertical = DompetkuDimens.SpaceMd,
                    ),
            ) {
                Text(
                    text = stringResource(R.string.pockets_asset_info_title),
                    style = DompetkuTextStyles.PinTitle,
                    color = DompetkuColors.TextHeading,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                Text(
                    text = stringResource(R.string.pockets_asset_info_body),
                    style = DompetkuTextStyles.InputBody,
                    color = DompetkuColors.TextMuted,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
                PrimaryButton(
                    text = stringResource(R.string.action_understood),
                    onClick = { showAssetInfoSheet = false },
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
            }
        }
    }

    if (showBannerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBannerSheet = false },
            sheetState = sheetState,
            containerColor = DompetkuColors.Surface,
            shape = DompetkuRadii.BottomSheetTop,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = DompetkuDimens.SpaceXl,
                        vertical = DompetkuDimens.SpaceMd,
                    ),
            ) {
                Text(
                    text = stringResource(R.string.pockets_banner_sheet_title),
                    style = DompetkuTextStyles.PinTitle,
                    color = DompetkuColors.TextHeading,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                Text(
                    text = stringResource(R.string.pockets_banner_sheet_body),
                    style = DompetkuTextStyles.InputBody,
                    color = DompetkuColors.TextMuted,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
                PrimaryButton(
                    text = stringResource(R.string.pockets_banner_sheet_cta),
                    onClick = {
                        showBannerSheet = false
                        onAddPocketClick()
                    },
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                SecondaryPillButton(
                    text = stringResource(R.string.pockets_menu_link),
                    onClick = {
                        showBannerSheet = false
                        onLinkProviderClick()
                    },
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
            }
        }
    }

    if (showReportsComingSoonSheet) {
        ComingSoonBottomSheet(
            title = stringResource(R.string.pockets_reports_coming_soon_title),
            description = stringResource(R.string.pockets_reports_coming_soon_body),
            secondaryActionLabel = stringResource(R.string.pockets_reports_open_history),
            onSecondaryAction = onOpenHistoryClick,
            onDismiss = { showReportsComingSoonSheet = false },
        )
    }
}

@Composable
private fun PocketSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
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
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = DompetkuTextStyles.InputBody.copy(color = DompetkuColors.TextPrimary),
            cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.pockets_search_hint),
                            style = DompetkuTextStyles.InputBody,
                            color = DompetkuColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )
        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(100)),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onQueryChange("") },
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
}

@Composable
private fun PocketFilterRow(
    selectedFilter: PocketFilter,
    onFilterSelected: (PocketFilter) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val filters = listOf(
        PocketFilter.ALL to R.string.pockets_filter_all,
        PocketFilter.MINE to R.string.pockets_filter_mine,
        PocketFilter.PROVIDER to R.string.pockets_filter_provider,
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            filters.forEach { (filter, labelRes) ->
                val isSelected = selectedFilter == filter
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) DompetkuColors.SurfaceInput else Color.Transparent,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160),
                    label = "filter_chip_bg_${filter.name}",
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) DompetkuColors.TextHeading else DompetkuColors.TextSecondary,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160),
                    label = "filter_chip_text_${filter.name}",
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = DompetkuDimens.FilterChipHeight)
                        .clip(DompetkuRadii.Pill)
                        .background(bgColor)
                        .pressScaleClickable(
                            role = Role.Tab,
                            onClick = { onFilterSelected(filter) },
                        )
                        .padding(horizontal = DompetkuDimens.SpaceMd, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = DompetkuTextStyles.InputBody.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))

        // Tombol "+" sticky di kanan sesuai Dompet.jpeg
        Box(
            modifier = Modifier
                .size(DompetkuDimens.FilterChipHeight)
                .clip(CircleShape)
                .pressScaleClickable(
                    role = Role.Button,
                    onClick = onAddClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_plus),
                contentDescription = stringResource(R.string.cd_add_pocket),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AsetSayaCard(
    totalAssets: Long,
    hideBalance: Boolean,
    onInfoClick: () -> Unit,
    onToggleHideBalance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DompetkuDimens.AsetCardMinHeight)
            .softCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Surface)
            .padding(
                start = DompetkuDimens.SpaceMd,
                end = DompetkuDimens.SpaceSm,
                top = DompetkuDimens.SpaceSm,
                bottom = DompetkuDimens.SpaceSm,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false),
        ) {
            Text(
                text = stringResource(R.string.pockets_asset_title),
                style = DompetkuTextStyles.CardHeader,
                color = DompetkuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .pressScaleClickable(
                        role = Role.Button,
                        onClick = onInfoClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(DompetkuColors.Primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "i",
                        style = DompetkuTextStyles.PillLabel.copy(fontSize = 12.sp),
                        color = DompetkuColors.OnPrimaryDark,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))

        HideBalanceText(
            amount = totalAssets,
            hidden = hideBalance,
            style = DompetkuTextStyles.CardHeader,
            color = DompetkuColors.TextPrimary,
            showEyeToggle = true,
            onToggleHidden = onToggleHideBalance,
            eyeIconSize = 23.dp,
        )
    }
}

@Composable
private fun PocketsPromoBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DompetkuDimens.PromoBannerMinHeight)
            .softCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Promo)
            .pressScaleClickable(
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        // Dekorasi bintang halus di sisi kanan (meniru tekstur banner ungu Dompet.jpeg)
        Canvas(modifier = Modifier.matchParentSize()) {
            fun drawSparkle(cx: Float, cy: Float, r: Float) {
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    quadraticTo(cx, cy, cx + r, cy)
                    quadraticTo(cx, cy, cx, cy + r)
                    quadraticTo(cx, cy, cx - r, cy)
                    quadraticTo(cx, cy, cx, cy - r)
                    close()
                }
                drawPath(p, color = DompetkuColors.PromoAccent)
            }
            drawSparkle(size.width * 0.84f, size.height * 0.22f, 14.dp.toPx())
            drawSparkle(size.width * 0.94f, size.height * 0.72f, 18.dp.toPx())
            drawSparkle(size.width * 0.64f, size.height * 0.16f, 9.dp.toPx())
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = DompetkuDimens.SpaceMd,
                    vertical = DompetkuDimens.SpaceSm,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.pockets_banner_line1),
                    style = DompetkuTextStyles.PillLabel,
                    color = DompetkuColors.Surface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.pockets_banner_line2),
                    style = DompetkuTextStyles.PillLabel,
                    color = DompetkuColors.Surface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))

            Box(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(DompetkuRadii.Pill)
                    .background(DompetkuColors.Primary)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.pockets_banner_cta),
                    style = DompetkuTextStyles.PillLabel,
                    color = DompetkuColors.OnPrimaryDark,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PocketMenuRow(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
        )
        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceMd))
        Text(
            text = label,
            style = DompetkuTextStyles.InputBody,
            color = DompetkuColors.TextPrimary,
        )
    }
}

/**
 * Animasi kemunculan bertahap (*staggered reveal*) kartu grid dompet saat layar pertama dibuka.
 * Otomatis instan jika pengaturan sistem "Hapus animasi" aktif.
 */
@Composable
private fun StaggeredGridReveal(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val alpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val offsetY = remember { Animatable(if (reduceMotion) 0f else 18f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            delay((index.coerceAtMost(8) * 45L))
            launch {
                alpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            }
            launch {
                offsetY.animateTo(0f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value
        },
    ) {
        content()
    }
}

private fun samplePocketsState(): PocketsUiState = PocketsUiState(
    isLoading = false,
    activePockets = listOf(
        Pocket(
            id = Pocket.MAIN_POCKET_ID,
            name = "Dompet Utama",
            type = Pocket.TYPE_MAIN,
            balance = 3_000L,
            iconKey = Pocket.ICON_KEY_MAIN,
            primary = true,
        ),
        Pocket(
            id = "sav1",
            name = "Tabungan Liburan",
            type = Pocket.TYPE_SAVINGS,
            balance = 1_250_000L,
            iconKey = "ic_pocket_savings",
        ),
        Pocket(
            id = "cash1",
            name = "Dompet Tunai",
            type = Pocket.TYPE_CASH,
            balance = 185_000L,
            iconKey = "ic_pocket_cash",
        ),
    ),
)

@Preview(showBackground = true, widthDp = 320, heightDp = 680)
@Composable
private fun PocketsScreenPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .amberHeaderGlow(),
        ) {
            PocketsScreen(
                uiState = samplePocketsState(),
                onSearchQueryChanged = {},
                onFilterSelected = {},
                onToggleHideBalance = {},
                onAddPocketClick = {},
                onLinkProviderClick = {},
                onLinkSpecificProviderClick = {},
                onPocketClick = {},
                onRestorePocket = {},
                onOpenHistoryClick = {},
                onRetry = {},
                onConsumeArchivedNotice = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PocketsScreenPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .amberHeaderGlow(),
        ) {
            PocketsScreen(
                uiState = samplePocketsState(),
                onSearchQueryChanged = {},
                onFilterSelected = {},
                onToggleHideBalance = {},
                onAddPocketClick = {},
                onLinkProviderClick = {},
                onLinkSpecificProviderClick = {},
                onPocketClick = {},
                onRestorePocket = {},
                onOpenHistoryClick = {},
                onRetry = {},
                onConsumeArchivedNotice = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun PocketsScreenPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .amberHeaderGlow(),
        ) {
            PocketsScreen(
                uiState = samplePocketsState(),
                onSearchQueryChanged = {},
                onFilterSelected = {},
                onToggleHideBalance = {},
                onAddPocketClick = {},
                onLinkProviderClick = {},
                onLinkSpecificProviderClick = {},
                onPocketClick = {},
                onRestorePocket = {},
                onOpenHistoryClick = {},
                onRetry = {},
                onConsumeArchivedNotice = {},
            )
        }
    }
}

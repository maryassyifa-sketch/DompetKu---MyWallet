package id.dompetku.dompetku.feature.cards

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import id.dompetku.dompetku.core.theme.LocalReduceMotion
import id.dompetku.dompetku.core.theme.PlusJakartaSans
import id.dompetku.dompetku.core.theme.StaggeredEntrance
import id.dompetku.dompetku.core.theme.dompetkuAmbientBackground
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.theme.subtleCardShadow
import id.dompetku.dompetku.core.theme.subtleDotPattern
import id.dompetku.dompetku.core.theme.verticalRotatedWordmark
import id.dompetku.dompetku.core.ui.EmptyState
import id.dompetku.dompetku.core.ui.ErrorBanner
import id.dompetku.dompetku.core.ui.ErrorStateCard
import id.dompetku.dompetku.core.ui.HideBalanceText
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.PrimaryButton
import id.dompetku.dompetku.core.ui.SecondaryPillButton
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.data.model.CardItem
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.repository.CardRules
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class CardTiltMode {
    FREE_3D,
    VERTICAL_ONLY,
    HORIZONTAL_ONLY,
}

/**
 * Layar Tab 4: Kartu sesuai referensi Kartu.jpeg & ARSITEKTUR.md bagian 5 (M7):
 * - Header "Kartu" + pil amber "Panduan" + tombol "?" bantuan + tombol "+" tambah kartu.
 * - Kartu vertikal bertema cream / yellow / dark dengan nama pemilik dan wordmark Dompetku
 *   (tanpa logo Jago atau Visa), masuk dengan skala & rotasi kecil, bisa dimiringkan ringan
 *   dengan geser lalu kembali dengan pegas, serta efek kilau saat diketuk.
 * - Baris dompet terhubung + saldo (HideBalanceText) di bawah kartu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsScreen(
    uiState: CardsUiState,
    onToggleHideBalance: () -> Unit,
    onAddCardClick: () -> Unit,
    onOpenPocketClick: (String) -> Unit,
    onDeleteCard: (String, () -> Unit) -> Unit,
    onClearActionError: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showGuideSheet by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var detailCardId by remember { mutableStateOf<String?>(null) }
    var cardToDelete by remember { mutableStateOf<CardItem?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val deletedMsg = stringResource(R.string.cards_deleted_snackbar)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val isCompactWidth = screenWidth < 348.dp
        val cardWidth = (screenWidth * 0.58f).coerceIn(184.dp, 224.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // 1. Header "Kartu" + pil "Panduan" + "?" + "+" (Kartu.jpeg)
            CardsHeaderBar(
                isCompactWidth = isCompactWidth,
                onGuideClick = { showGuideSheet = true },
                onHelpClick = { showHelpSheet = true },
                onAddClick = onAddCardClick,
            )

            uiState.actionErrorRes?.let { errRes ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DompetkuDimens.ScreenPaddingH, vertical = 4.dp),
                ) {
                    ErrorBanner(
                        message = stringResource(errRes),
                        actionLabel = stringResource(R.string.action_understood),
                        onActionClick = onClearActionError,
                    )
                }
            }

            if (uiState.loadErrorRes != null && uiState.cards.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DompetkuDimens.ScreenPaddingH, vertical = 4.dp),
                ) {
                    ErrorBanner(
                        message = stringResource(uiState.loadErrorRes),
                        actionLabel = stringResource(R.string.action_retry),
                        onActionClick = onRetry,
                    )
                }
            }

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DompetkuDimens.ScreenPaddingH, vertical = DompetkuDimens.SpaceMd),
                    ) {
                        LoadingStateSkeleton()
                    }
                }

                uiState.loadErrorRes != null && uiState.cards.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DompetkuDimens.ScreenPaddingH, vertical = DompetkuDimens.SpaceMd),
                    ) {
                        ErrorStateCard(
                            message = stringResource(uiState.loadErrorRes),
                            onRetry = onRetry,
                        )
                    }
                }

                uiState.cards.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DompetkuDimens.ScreenPaddingH, vertical = DompetkuDimens.SpaceXl),
                    ) {
                        EmptyState(
                            title = stringResource(R.string.cards_empty_title),
                            subtitle = stringResource(R.string.cards_empty_subtitle),
                            iconRes = R.drawable.ic_feature_credit_card,
                            actionLabel = stringResource(R.string.cards_empty_cta),
                            onActionClick = onAddCardClick,
                        )
                    }
                }

                else -> {
                    Spacer(modifier = Modifier.height(if (isCompactWidth) 26.dp else 44.dp))

                    val pagerState = rememberPagerState(pageCount = { uiState.cards.size })
                    val hasMultipleCards = uiState.cards.size > 1
                    val reduceMotion = LocalReduceMotion.current
                    val pagerHorizontalPadding = if (hasMultipleCards) {
                        ((screenWidth - cardWidth) / 2f - 14.dp).coerceAtLeast(20.dp)
                    } else {
                        0.dp
                    }

                    HorizontalPager(
                        state = pagerState,
                        key = { page -> uiState.cards.getOrNull(page)?.id ?: page },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = pagerHorizontalPadding),
                        pageSpacing = if (hasMultipleCards) 12.dp else 0.dp,
                    ) { page ->
                        val card = uiState.cards.getOrNull(page) ?: return@HorizontalPager
                        val linkedPocket = uiState.pocketFor(card)

                        CardShowcasePage(
                            card = card,
                            linkedPocket = linkedPocket,
                            cardWidth = cardWidth,
                            isCompactWidth = isCompactWidth,
                            isCarouselPage = hasMultipleCards,
                            hideBalance = uiState.hideBalance,
                            tiltMode = if (hasMultipleCards) CardTiltMode.VERTICAL_ONLY else CardTiltMode.FREE_3D,
                            reduceMotion = reduceMotion,
                            pageOffsetProvider = {
                                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            },
                            onToggleHideBalance = onToggleHideBalance,
                            onCardClick = {
                                onClearActionError()
                                detailCardId = card.id
                            },
                            onPocketClick = {
                                if (linkedPocket != null) {
                                    onOpenPocketClick(linkedPocket.id)
                                }
                            },
                        )
                    }

                    // Indikator halaman (saat lebih dari 1 kartu)
                    if (hasMultipleCards) {
                        Spacer(modifier = Modifier.height(22.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(uiState.cards.size) { idx ->
                                val selected = pagerState.currentPage == idx
                                val dotWidth by animateDpAsState(
                                    targetValue = if (selected) 22.dp else 7.dp,
                                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
                                    label = "card_pager_dot_$idx",
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(width = dotWidth, height = 7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) DompetkuColors.Primary else DompetkuColors.IconInactiveFill,
                                        ),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Petunjuk gestur halus
                    Text(
                        text = stringResource(R.string.cards_tilt_hint),
                        style = DompetkuTextStyles.PocketSubtitle.copy(fontSize = 11.5.sp),
                        color = DompetkuColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DompetkuDimens.SpaceLg),
                    )
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SectionGap))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = DompetkuDimens.ScreenPaddingH, vertical = DompetkuDimens.SpaceXs),
        )
    }

    // Bottom Sheet "Panduan"
    if (showGuideSheet) {
        CardsGuideBottomSheet(
            onDismiss = { showGuideSheet = false },
            onAddCardClick = {
                showGuideSheet = false
                onAddCardClick()
            },
        )
    }

    // Bottom Sheet "?" (Bantuan)
    if (showHelpSheet) {
        CardsHelpBottomSheet(
            onDismiss = { showHelpSheet = false },
        )
    }

    // Bottom Sheet Detail Kartu (saat kartu diketuk — selalu baca data kartu terbaru dari uiState)
    val activeDetailCard = detailCardId?.let { id -> uiState.cards.firstOrNull { it.id == id } }
    activeDetailCard?.let { card ->
        val linkedPocket = uiState.pocketFor(card)
        CardDetailBottomSheet(
            card = card,
            linkedPocket = linkedPocket,
            isDeleting = uiState.isDeletingCardId == card.id,
            onDismiss = { detailCardId = null },
            onOpenPocketClick = {
                detailCardId = null
                if (linkedPocket != null) {
                    onOpenPocketClick(linkedPocket.id)
                }
            },
            onRequestDelete = {
                detailCardId = null
                cardToDelete = card
            },
        )
    }

    // Dialog Konfirmasi Hapus Kartu
    cardToDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { cardToDelete = null },
            containerColor = DompetkuColors.Surface,
            title = {
                Text(
                    text = stringResource(R.string.cards_delete_dialog_title),
                    style = DompetkuTextStyles.SectionTitle,
                    color = DompetkuColors.TextHeading,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.cards_delete_dialog_body, card.holderName),
                    style = DompetkuTextStyles.InputBody,
                    color = DompetkuColors.TextMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = card.id
                        cardToDelete = null
                        onDeleteCard(id) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    message = deletedMsg,
                                    duration = SnackbarDuration.Short,
                                )
                            }
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.cards_delete_confirm),
                        style = DompetkuTextStyles.PillLabel,
                        color = DompetkuColors.Expense,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { cardToDelete = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = DompetkuTextStyles.PillLabel,
                        color = DompetkuColors.TextMuted,
                    )
                }
            },
        )
    }
}

@Composable
private fun CardsHeaderBar(
    isCompactWidth: Boolean,
    onGuideClick: () -> Unit,
    onHelpClick: () -> Unit,
    onAddClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = DompetkuDimens.ScreenPaddingH,
                end = DompetkuDimens.ScreenPaddingH,
                top = DompetkuDimens.HeaderTitleTopOffset,
                bottom = DompetkuDimens.HeaderTitleBottomGap,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.title_cards),
            style = DompetkuTextStyles.ScreenTitle.copy(
                fontSize = if (isCompactWidth) 28.sp else 32.sp,
            ),
            color = DompetkuColors.TextHeading,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 4.dp else 8.dp),
        ) {
            // Pil "Panduan" (menggantikan "Cek Promo" pada Kartu.jpeg)
            Box(
                modifier = Modifier
                    .heightIn(min = if (isCompactWidth) 30.dp else 32.dp)
                    .clip(DompetkuRadii.Pill)
                    .background(DompetkuColors.Primary)
                    .pressScaleClickable(
                        pressedScale = 0.94f,
                        role = Role.Button,
                        hapticFeedback = true,
                        onClick = onGuideClick,
                    )
                    .padding(
                        horizontal = if (isCompactWidth) 12.dp else 18.dp,
                        vertical = 6.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.cards_btn_guide),
                    style = DompetkuTextStyles.ActionLink.copy(
                        fontSize = if (isCompactWidth) 12.5.sp else 14.sp,
                    ),
                    color = DompetkuColors.OnPrimaryDark,
                    maxLines = 1,
                )
            }

            // Tombol "?" bantuan
            val helpCd = stringResource(R.string.cd_cards_help)
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            Box(
                modifier = Modifier
                    .size(if (isCompactWidth) 36.dp else 40.dp)
                    .clip(CircleShape)
                    .semantics { contentDescription = helpCd }
                    .pressScaleClickable(
                        pressedScale = 0.9f,
                        role = Role.Button,
                        hapticFeedback = true,
                        onClick = onHelpClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(DompetkuColors.Primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "?",
                        style = DompetkuTextStyles.ActionLink.copy(
                            fontSize = (14f / fontScale.coerceAtMost(1.25f)).sp,
                            lineHeight = (15f / fontScale.coerceAtMost(1.25f)).sp,
                        ),
                        color = DompetkuColors.OnPrimaryDark,
                    )
                }
            }

            // Tombol "+" tambah kartu
            Box(
                modifier = Modifier
                    .size(if (isCompactWidth) 36.dp else 40.dp)
                    .clip(CircleShape)
                    .pressScaleClickable(
                        pressedScale = 0.9f,
                        role = Role.Button,
                        hapticFeedback = true,
                        onClick = onAddClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_plus),
                    contentDescription = stringResource(R.string.cd_cards_add),
                    modifier = Modifier.size(if (isCompactWidth) 19.dp else 21.dp),
                )
            }
        }
    }
}

@Composable
private fun CardShowcasePage(
    card: CardItem,
    linkedPocket: Pocket?,
    cardWidth: Dp,
    isCompactWidth: Boolean,
    isCarouselPage: Boolean,
    hideBalance: Boolean,
    tiltMode: CardTiltMode,
    reduceMotion: Boolean,
    pageOffsetProvider: () -> Float,
    onToggleHideBalance: () -> Unit,
    onCardClick: () -> Unit,
    onPocketClick: () -> Unit,
) {
    val density = LocalDensity.current.density
    val archivedSuffix = stringResource(R.string.cards_pocket_archived_suffix)
    val pocketDisplayName = when {
        linkedPocket == null -> stringResource(R.string.cards_unlinked_pocket)
        linkedPocket.archived -> "${linkedPocket.name}$archivedSuffix"
        else -> linkedPocket.name
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (!reduceMotion && isCarouselPage) {
                    val pageOffset = pageOffsetProvider().coerceIn(-1f, 1f)
                    val absOffset = abs(pageOffset)
                    val scale = 1f - (absOffset * 0.07f)
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - (absOffset * 0.24f)
                    rotationY = pageOffset * -10f
                } else {
                    scaleX = 1f
                    scaleY = 1f
                    alpha = 1f
                    rotationY = 0f
                }
                cameraDistance = 14f * density
            },
    ) {
        val alignedStart = ((maxWidth - cardWidth) / 2f).coerceAtLeast(
            if (isCarouselPage) 6.dp else DompetkuDimens.ScreenPaddingH,
        )
        val bottomRowStart = when {
            isCompactWidth && isCarouselPage -> 6.dp
            isCompactWidth -> (alignedStart - 16.dp).coerceAtLeast(DompetkuDimens.ScreenPaddingH)
            else -> alignedStart
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
        ) {
            StaggeredEntrance(
                index = 0,
                stepDelayMs = 40,
                initialOffsetYDp = 10.dp,
                modifier = Modifier.padding(
                    start = alignedStart + 2.dp,
                    end = if (isCarouselPage) 6.dp else DompetkuDimens.ScreenPaddingH,
                ),
            ) {
                Text(
                    text = card.holderName,
                    style = DompetkuTextStyles.InputBody.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.5.sp,
                    ),
                    color = DompetkuColors.CardOwnerGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            VirtualCard(
                holderName = card.holderName,
                theme = card.theme,
                last4 = card.last4,
                animateEntrance = true,
                interactiveTilt = true,
                tiltMode = tiltMode,
                onClick = onCardClick,
                modifier = Modifier
                    .padding(start = alignedStart)
                    .width(cardWidth),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Baris dompet terhubung + saldo sejajar tepi kiri kartu dan leluasa ke kanan (Kartu.jpeg)
            StaggeredEntrance(
                index = 1,
                stepDelayMs = 60,
                initialOffsetYDp = 10.dp,
                modifier = Modifier.padding(
                    start = bottomRowStart,
                    end = if (isCarouselPage) 6.dp else DompetkuDimens.ScreenPaddingH,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(DompetkuRadii.CardSmall)
                            .pressScaleClickable(
                                pressedScale = 0.96f,
                                enabled = linkedPocket != null,
                                role = Role.Button,
                                onClick = onPocketClick,
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_link_chain),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = pocketDisplayName,
                            style = DompetkuTextStyles.InputBody.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = if (isCompactWidth) 13.sp else 14.sp,
                            ),
                            color = DompetkuColors.CardOwnerGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    HideBalanceText(
                        amount = linkedPocket?.balance ?: 0L,
                        hidden = hideBalance,
                        style = DompetkuTextStyles.PocketBalance.copy(
                            fontSize = if (isCompactWidth) 12.5.sp else 14.5.sp,
                        ),
                        color = DompetkuColors.TextHeading,
                        showEyeToggle = true,
                        onToggleHidden = onToggleHideBalance,
                        eyeIconSize = 18.dp,
                    )
                }
            }
        }
    }
}

/**
 * Kartu virtual vertikal Dompetku (ARSITEKTUR.md §5 — VirtualCard).
 * - Proporsi 1 : 1.59 (`aspectRatio(0.629f)`) mengikuti Kartu.jpeg.
 * - Tema `cream`, `yellow`, dan `dark` dengan gradasi 2-warna + pola geometris guilloché & titik halus.
 * - Wordmark vertikal "Dompetku" + nama pemilik + "DOMPETKU / Virtual" (tanpa logo Jago/Visa).
 * - Animasi masuk dengan skala & rotasi kecil, interaksi geser miring 3D yang kembali dengan pegas,
 *   dan sapuan kilau (sheen) saat diketuk.
 */
@Composable
fun VirtualCard(
    holderName: String,
    theme: String,
    modifier: Modifier = Modifier,
    last4: String? = null,
    animateEntrance: Boolean = false,
    interactiveTilt: Boolean = true,
    tiltMode: CardTiltMode = CardTiltMode.FREE_3D,
    onClick: (() -> Unit)? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val latestOnClick by rememberUpdatedState(onClick)

    val normalizedTheme = CardRules.normalizeThemeOrDefault(theme)
    val colorAnimSpec = tween<Color>(durationMillis = if (reduceMotion) 0 else 280)

    val bgStart by animateColorAsState(
        targetValue = when (normalizedTheme) {
            CardItem.THEME_YELLOW -> DompetkuColors.CardYellowStart
            CardItem.THEME_DARK -> DompetkuColors.CardDark
            else -> DompetkuColors.CardCreamStart
        },
        animationSpec = colorAnimSpec,
        label = "card_bg_start",
    )
    val bgEnd by animateColorAsState(
        targetValue = when (normalizedTheme) {
            CardItem.THEME_YELLOW -> DompetkuColors.CardYellowEnd
            CardItem.THEME_DARK -> DompetkuColors.CardDarkEnd
            else -> DompetkuColors.CardCreamEnd
        },
        animationSpec = colorAnimSpec,
        label = "card_bg_end",
    )
    val borderColor by animateColorAsState(
        targetValue = when (normalizedTheme) {
            CardItem.THEME_YELLOW -> DompetkuColors.CardYellowBorder
            CardItem.THEME_DARK -> DompetkuColors.CardDarkBorder
            else -> DompetkuColors.CardCreamBorder
        },
        animationSpec = colorAnimSpec,
        label = "card_border",
    )
    val wordmarkColor by animateColorAsState(
        targetValue = when (normalizedTheme) {
            CardItem.THEME_YELLOW -> DompetkuColors.OnPrimaryDark.copy(alpha = 0.88f)
            CardItem.THEME_DARK -> DompetkuColors.Primary
            else -> DompetkuColors.PrimaryVibrant
        },
        animationSpec = colorAnimSpec,
        label = "card_wordmark",
    )
    val holderColor by animateColorAsState(
        targetValue = when (normalizedTheme) {
            CardItem.THEME_DARK -> DompetkuColors.CardCreamStart
            CardItem.THEME_YELLOW -> DompetkuColors.OnPrimaryDark
            else -> Color(0xFF1A1712)
        },
        animationSpec = colorAnimSpec,
        label = "card_holder",
    )
    val subTextColor by animateColorAsState(
        targetValue = when (normalizedTheme) {
            CardItem.THEME_DARK -> Color(0xFFA8A298)
            CardItem.THEME_YELLOW -> Color(0xFF4A2C00)
            else -> DompetkuColors.TextSecondary
        },
        animationSpec = colorAnimSpec,
        label = "card_subtext",
    )

    // Animasi masuk kartu: skala & rotasi kecil dengan pegas
    val entranceScale = remember { Animatable(if (animateEntrance && !reduceMotion) 0.88f else 1f) }
    val entranceRotZ = remember { Animatable(if (animateEntrance && !reduceMotion) -4.2f else 0f) }
    val entranceRotY = remember { Animatable(if (animateEntrance && !reduceMotion) -11f else 0f) }
    val entranceAlpha = remember { Animatable(if (animateEntrance && !reduceMotion) 0f else 1f) }

    LaunchedEffect(animateEntrance, reduceMotion) {
        if (!animateEntrance || reduceMotion) {
            entranceScale.snapTo(1f)
            entranceRotZ.snapTo(0f)
            entranceRotY.snapTo(0f)
            entranceAlpha.snapTo(1f)
        } else {
            val springSpec = spring<Float>(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            )
            launch { entranceAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
            launch { entranceScale.animateTo(1f, springSpec) }
            launch { entranceRotZ.animateTo(0f, springSpec) }
            launch { entranceRotY.animateTo(0f, springSpec) }
        }
    }

    // Animasi miring ringan interaktif 3D + kembali dengan pegas (satu job tunggal agar snap/return tidak pernah balapan)
    val tiltRotX = remember { Animatable(0f) }
    val tiltRotY = remember { Animatable(0f) }
    val tapScale = remember { Animatable(1f) }
    val sheenProgress = remember { Animatable(-0.6f) }
    var tiltJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(interactiveTilt, tiltMode, reduceMotion) {
        tiltJob?.cancel()
        tiltJob = null
        tiltRotX.snapTo(0f)
        tiltRotY.snapTo(0f)
    }

    fun snapTilt(nextX: Float, nextY: Float) {
        tiltJob?.cancel()
        tiltJob = scope.launch {
            tiltRotX.snapTo(nextX)
            tiltRotY.snapTo(nextY)
        }
    }

    fun springTiltBack() {
        tiltJob?.cancel()
        tiltJob = scope.launch {
            val returnSpring = spring<Float>(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
            launch { tiltRotX.animateTo(0f, returnSpring) }
            launch { tiltRotY.animateTo(0f, returnSpring) }
        }
    }

    val gestureModifier = if (interactiveTilt && !reduceMotion) {
        val tiltMod = when (tiltMode) {
            CardTiltMode.FREE_3D -> Modifier.pointerInput(tiltMode, reduceMotion) {
                var accX = 0f
                var accY = 0f
                detectDragGestures(
                    onDragStart = {
                        tiltJob?.cancel()
                        accX = tiltRotX.value
                        accY = tiltRotY.value
                    },
                    onDragEnd = { springTiltBack() },
                    onDragCancel = { springTiltBack() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accY = (accY + dragAmount.x * 0.11f).coerceIn(-14f, 14f)
                        accX = (accX - dragAmount.y * 0.11f).coerceIn(-12f, 12f)
                        snapTilt(accX, accY)
                    },
                )
            }

            CardTiltMode.VERTICAL_ONLY -> Modifier.pointerInput(tiltMode, reduceMotion) {
                var accX = 0f
                var accY = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        tiltJob?.cancel()
                        accX = tiltRotX.value
                        accY = tiltRotY.value
                    },
                    onDragEnd = { springTiltBack() },
                    onDragCancel = { springTiltBack() },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        accX = (accX - dragAmount * 0.12f).coerceIn(-12f, 12f)
                        accY = (accY + dragAmount * 0.04f).coerceIn(-6f, 6f)
                        snapTilt(accX, accY)
                    },
                )
            }

            CardTiltMode.HORIZONTAL_ONLY -> Modifier.pointerInput(tiltMode, reduceMotion) {
                var accX = 0f
                var accY = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        tiltJob?.cancel()
                        accX = tiltRotX.value
                        accY = tiltRotY.value
                    },
                    onDragEnd = { springTiltBack() },
                    onDragCancel = { springTiltBack() },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        accY = (accY + dragAmount * 0.12f).coerceIn(-15f, 15f)
                        accX = (accX - dragAmount * 0.03f).coerceIn(-5f, 5f)
                        snapTilt(accX, accY)
                    },
                )
            }
        }
        tiltMod.pointerInput(interactiveTilt, reduceMotion) {
            detectTapGestures(
                onPress = {
                    scope.launch { tapScale.animateTo(0.97f, tween(90)) }
                    tryAwaitRelease()
                    scope.launch {
                        tapScale.animateTo(
                            1f,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        )
                    }
                },
                onTap = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        sheenProgress.snapTo(-0.5f)
                        sheenProgress.animateTo(
                            targetValue = 1.6f,
                            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                        )
                    }
                    latestOnClick?.invoke()
                },
            )
        }
    } else if (onClick != null) {
        Modifier.pointerInput(Unit) {
            detectTapGestures(onTap = { latestOnClick?.invoke() })
        }
    } else {
        Modifier
    }

    val cardClickLabel = stringResource(R.string.cards_detail_title)
    val accessibilityModifier = if (onClick != null) {
        Modifier
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick(label = cardClickLabel) {
                    latestOnClick?.invoke()
                    true
                }
            }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (
                        event.key == Key.Enter ||
                            event.key == Key.NumPadEnter ||
                            event.key == Key.Spacebar ||
                            event.key == Key.DirectionCenter
                        )
                ) {
                    latestOnClick?.invoke()
                    true
                } else {
                    false
                }
            }
            .focusable()
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(0.629f)
            .graphicsLayer {
                val combinedScale = entranceScale.value * tapScale.value
                scaleX = combinedScale
                scaleY = combinedScale
                alpha = entranceAlpha.value
                rotationZ = entranceRotZ.value
                rotationX = tiltRotX.value
                rotationY = entranceRotY.value + tiltRotY.value
                cameraDistance = 14f * density
            }
            .softCardShadow(shape = DompetkuRadii.CardSmall, elevation = 6.dp)
            .clip(DompetkuRadii.CardSmall)
            .background(
                Brush.linearGradient(
                    colors = listOf(bgStart, bgEnd),
                    start = Offset.Zero,
                    end = Offset(600f, 950f),
                ),
            )
            .border(DompetkuDimens.BorderWidthThin, borderColor, DompetkuRadii.CardSmall)
            .then(accessibilityModifier)
            .then(gestureModifier),
    ) {
        val isCompactCard = maxWidth < 165.dp
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        // Tipografi grafis pada permukaan kartu diskalakan proporsional terhadap lebar kartu agar
        // tidak pernah terpotong pada fontScale 1.3x (320-420 dp).
        val artworkScale = 1f / fontScale.coerceAtMost(1.35f)
        val wordmarkSp = ((maxWidth.value * 0.145f).coerceIn(20f, 30f) * artworkScale).sp
        val holderSp = ((if (isCompactCard) 9.5f else 11.8f) * (1f / fontScale.coerceAtMost(1.15f))).sp
        val brandCapsSp = ((maxWidth.value * 0.056f).coerceIn(8.8f, 12.2f) * artworkScale).sp
        val virtualSubSp = ((maxWidth.value * 0.046f).coerceIn(7.8f, 10.2f) * artworkScale).sp

        // Pola guilloché halus + dot-matrix + kilau dinamis saat miring/diketuk
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val patternBase = if (normalizedTheme == CardItem.THEME_DARK) {
                DompetkuColors.Primary
            } else {
                wordmarkColor
            }

            // Busur konsentris tipis di pojok kanan-atas
            val arcCenter = Offset(w * 0.92f, h * 0.14f)
            drawCircle(
                color = patternBase.copy(alpha = 0.08f),
                radius = w * 0.34f,
                center = arcCenter,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = patternBase.copy(alpha = 0.055f),
                radius = w * 0.52f,
                center = arcCenter,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Micro dot-matrix tipis di area kanan-atas yang polos
            val step = 11.dp.toPx()
            val dotR = 1.1.dp.toPx()
            for (row in 0 until 4) {
                for (col in 0 until 4) {
                    val alpha = 0.085f * ((col + 1) / 4f) * (1f - row / 5f)
                    drawCircle(
                        color = patternBase.copy(alpha = alpha),
                        radius = dotR,
                        center = Offset(w - 14.dp.toPx() - (3 - col) * step, 16.dp.toPx() + row * step),
                    )
                }
            }

            // Kilau dinamis mengikuti sudut miring 3D saat pengguna menggeser kartu
            val tiltMagnitude = (abs(tiltRotX.value) + abs(tiltRotY.value)) / 26f
            if (tiltMagnitude > 0.02f) {
                val shiftX = w * (0.5f + tiltRotY.value / 28f)
                val shiftY = h * (0.5f - tiltRotX.value / 24f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.26f * tiltMagnitude).coerceAtMost(0.24f)),
                            Color.Transparent,
                        ),
                        center = Offset(shiftX, shiftY),
                        radius = w * 0.9f,
                    ),
                )
            }

            // Sapuan kilau diagonal (sheen sweep) saat kartu diketuk
            val p = sheenProgress.value
            if (p in -0.45f..1.55f) {
                val bandStart = Offset(w * (p - 0.35f), h * (p - 0.25f))
                val bandEnd = Offset(w * (p + 0.35f), h * (p + 0.25f))
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.34f),
                            Color.Transparent,
                        ),
                        start = bandStart,
                        end = bandEnd,
                    ),
                )
            }
        }

        // Konten Kartu: Wordmark vertikal Dompetku di kiri + Nama & DOMPETKU Virtual di kanan
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isCompactCard) 10.dp else 14.dp,
                    vertical = if (isCompactCard) 12.dp else 16.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Sisi Kiri: Wordmark vertikal "Dompetku" + 3 titik aksen koin khas Dompetku
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = wordmarkSp,
                    letterSpacing = (-0.8).sp,
                    color = wordmarkColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clearAndSetSemantics {}
                        .verticalRotatedWordmark(),
                )
                Spacer(modifier = Modifier.height(if (isCompactCard) 6.dp else 10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactCard) 3.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(if (isCompactCard) 4.dp else 5.5.dp)
                                .clip(CircleShape)
                                .background(wordmarkColor),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(if (isCompactCard) 4.dp else 8.dp))

            // Sisi Kanan: Nama pemilik di tengah + label DOMPETKU Virtual di kanan bawah
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Spacer(modifier = Modifier.height(if (isCompactCard) 14.dp else 24.dp))

                Text(
                    text = holderName.ifBlank { stringResource(R.string.auth_default_user_name) },
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = holderSp,
                    lineHeight = (holderSp.value + 3.5f).sp,
                    color = holderColor,
                    textAlign = TextAlign.End,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (!last4.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.trx_card_masked_last4, last4),
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = ((if (isCompactCard) 8.5f else 10f) * artworkScale).sp,
                            color = subTextColor,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = stringResource(R.string.cards_brand_caps),
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = brandCapsSp,
                        letterSpacing = 0.35.sp,
                        color = subTextColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = stringResource(R.string.cards_virtual_subtitle),
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = virtualSubSp,
                        color = subTextColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardsGuideBottomSheet(
    onDismiss: () -> Unit,
    onAddCardClick: () -> Unit,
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
                .padding(horizontal = DompetkuDimens.SpaceLg, vertical = DompetkuDimens.SpaceSm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.cards_guide_title),
                    style = DompetkuTextStyles.PinTitle,
                    color = DompetkuColors.TextHeading,
                    modifier = Modifier.weight(1f),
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
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.cards_guide_subtitle),
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextMuted,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            GuideInfoCard(
                title = stringResource(R.string.cards_guide_step1_title),
                body = stringResource(R.string.cards_guide_step1_desc),
            )
            Spacer(modifier = Modifier.height(10.dp))
            GuideInfoCard(
                title = stringResource(R.string.cards_guide_step2_title),
                body = stringResource(R.string.cards_guide_step2_desc),
            )
            Spacer(modifier = Modifier.height(10.dp))
            GuideInfoCard(
                title = stringResource(R.string.cards_guide_step3_title),
                body = stringResource(R.string.cards_guide_step3_desc),
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            PrimaryButton(
                text = stringResource(R.string.cards_guide_cta),
                onClick = onAddCardClick,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
            SecondaryPillButton(
                text = stringResource(R.string.action_understood),
                onClick = onDismiss,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardsHelpBottomSheet(
    onDismiss: () -> Unit,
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
                .padding(horizontal = DompetkuDimens.SpaceLg, vertical = DompetkuDimens.SpaceSm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.cards_help_title),
                    style = DompetkuTextStyles.PinTitle,
                    color = DompetkuColors.TextHeading,
                    modifier = Modifier.weight(1f),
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

            GuideInfoCard(
                title = stringResource(R.string.cards_help_q1_title),
                body = stringResource(R.string.cards_help_q1_body),
            )
            Spacer(modifier = Modifier.height(10.dp))
            GuideInfoCard(
                title = stringResource(R.string.cards_help_q2_title),
                body = stringResource(R.string.cards_help_q2_body),
            )
            Spacer(modifier = Modifier.height(10.dp))
            GuideInfoCard(
                title = stringResource(R.string.cards_help_q3_title),
                body = stringResource(R.string.cards_help_q3_body),
            )

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            PrimaryButton(
                text = stringResource(R.string.action_understood),
                onClick = onDismiss,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
        }
    }
}

@Composable
private fun GuideInfoCard(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DompetkuRadii.CardMedium)
            .background(DompetkuColors.Background)
            .padding(DompetkuDimens.SpaceMd),
    ) {
        Text(
            text = title,
            style = DompetkuTextStyles.PocketBalance,
            color = DompetkuColors.TextHeading,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = body,
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextMuted,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardDetailBottomSheet(
    card: CardItem,
    linkedPocket: Pocket?,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onOpenPocketClick: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val themeName = when (CardRules.normalizeThemeOrDefault(card.theme)) {
        CardItem.THEME_YELLOW -> stringResource(R.string.cards_theme_yellow)
        CardItem.THEME_DARK -> stringResource(R.string.cards_theme_dark)
        else -> stringResource(R.string.cards_theme_cream)
    }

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
                .padding(horizontal = DompetkuDimens.SpaceLg, vertical = DompetkuDimens.SpaceSm),
        ) {
            Text(
                text = stringResource(R.string.cards_detail_title),
                style = DompetkuTextStyles.PinTitle,
                color = DompetkuColors.TextHeading,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DompetkuRadii.CardMedium)
                    .background(DompetkuColors.Background)
                    .padding(DompetkuDimens.SpaceMd),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CardDetailRow(stringResource(R.string.cards_detail_holder_label), card.holderName)
                HorizontalDivider(color = DompetkuColors.Divider)
                CardDetailRow(stringResource(R.string.cards_detail_theme_label), themeName)
                HorizontalDivider(color = DompetkuColors.Divider)
                CardDetailRow(
                    stringResource(R.string.cards_detail_last4_label),
                    card.last4?.let { stringResource(R.string.trx_card_masked_last4, it) }
                        ?: stringResource(R.string.cards_detail_last4_none),
                )
                HorizontalDivider(color = DompetkuColors.Divider)
                CardDetailRow(
                    stringResource(R.string.cards_detail_pocket_label),
                    linkedPocket?.let { "${it.name} (${RupiahFormat.format(it.balance)})" }
                        ?: stringResource(R.string.cards_unlinked_pocket),
                )
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            if (linkedPocket != null) {
                PrimaryButton(
                    text = stringResource(R.string.cards_detail_open_pocket),
                    onClick = onOpenPocketClick,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
            }
            SecondaryPillButton(
                text = stringResource(R.string.cards_detail_delete_btn),
                loading = isDeleting,
                onClick = onRequestDelete,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
        }
    }
}

@Composable
private fun CardDetailRow(label: String, value: String) {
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

private fun sampleCardsUiState(): CardsUiState {
    val main = Pocket(
        id = "main",
        name = "Dompet Utama",
        type = Pocket.TYPE_MAIN,
        balance = 1_250_000L,
        iconKey = Pocket.ICON_KEY_MAIN,
        primary = true,
    )
    return CardsUiState(
        isLoading = false,
        activePockets = listOf(main),
        allPocketsMap = mapOf(main.id to main),
        defaultHolderName = "Muhammad Arya Syifa",
        cards = listOf(
            CardItem(
                id = "c1",
                holderName = "Muhammad Arya Syifa",
                pocketId = "main",
                last4 = "1697",
                theme = CardItem.THEME_CREAM,
            ),
        ),
    )
}

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun CardsScreenPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .dompetkuAmbientBackground(),
        ) {
            CardsScreen(
                uiState = sampleCardsUiState(),
                onToggleHideBalance = {},
                onAddCardClick = {},
                onOpenPocketClick = {},
                onDeleteCard = { _, _ -> },
                onClearActionError = {},
                onRetry = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun CardsScreenPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .dompetkuAmbientBackground(),
        ) {
            CardsScreen(
                uiState = sampleCardsUiState(),
                onToggleHideBalance = {},
                onAddCardClick = {},
                onOpenPocketClick = {},
                onDeleteCard = { _, _ -> },
                onClearActionError = {},
                onRetry = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun CardsScreenPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .dompetkuAmbientBackground(),
        ) {
            CardsScreen(
                uiState = sampleCardsUiState(),
                onToggleHideBalance = {},
                onAddCardClick = {},
                onOpenPocketClick = {},
                onDeleteCard = { _, _ -> },
                onClearActionError = {},
                onRetry = {},
            )
        }
    }
}

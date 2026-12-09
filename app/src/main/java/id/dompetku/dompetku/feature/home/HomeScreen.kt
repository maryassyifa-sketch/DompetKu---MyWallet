package id.dompetku.dompetku.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
import com.google.firebase.Timestamp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.LocalReduceMotion
import id.dompetku.dompetku.core.theme.StaggeredEntrance
import id.dompetku.dompetku.core.theme.dompetkuAmbientBackground
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.theme.subtleCardShadow
import id.dompetku.dompetku.core.theme.subtleDotPattern
import id.dompetku.dompetku.core.ui.AnimatedEyeToggle
import id.dompetku.dompetku.core.ui.ComingSoonBottomSheet
import id.dompetku.dompetku.core.ui.ComingSoonMicroBadge
import id.dompetku.dompetku.core.ui.EmptyState
import id.dompetku.dompetku.core.ui.ErrorBanner
import id.dompetku.dompetku.core.ui.ErrorStateCard
import id.dompetku.dompetku.core.ui.HideBalanceText
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.MoreFeaturesBottomSheet
import id.dompetku.dompetku.core.ui.SectionHeader
import id.dompetku.dompetku.core.ui.ShortcutTile
import id.dompetku.dompetku.core.ui.TransactionRow
import id.dompetku.dompetku.data.model.AppUser
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.feature.transactions.TransactionDetailBottomSheet

private data class HomeComingSoonPayload(
    val title: String,
    val description: String,
    @param:DrawableRes val iconRes: Int,
    val isReports: Boolean = false,
)

/**
 * Layar Tab 1: Beranda (HomeScreen — M6a).
 * Susunan meniru Beranda.jpeg, warna dan gaya mengikuti Dompet/Transaksi/Kartu (ARSITEKTUR.md K9):
 * - Header logo Dompetku + avatar inisial (menuju Profile).
 * - Kartu gabungan BalanceHeroCard (gradien 2-warna amber + pola + saldo menghitung naik + mata crossfade
 *   + chip dompet utama + Lihat Semua Dompet) & 5 aksi cepat (Transfer, Dompet, Catat, Laporan, Lainnya).
 * - Banner informasi Dompetku dengan ilustrasi dompet & koin buatan sendiri + pola dot halus.
 * - Kartu Shortcut 4x2 (aktif MVP + Kurs & fitur "Segera hadir").
 * - Kartu Aktivitas Terbaru (hingga 5 transaksi dari Firestore + "Lihat Semua").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onToggleHideBalance: () -> Unit,
    onProfileClick: () -> Unit,
    onPrimaryPocketClick: (String) -> Unit,
    onSeeAllPocketsClick: () -> Unit,
    onAddPocketClick: () -> Unit,
    onTransferClick: () -> Unit,
    onAddIncomeClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onLinkProviderClick: () -> Unit,
    onOpenHistoryClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showRecordChooserSheet by remember { mutableStateOf(false) }
    var showMoreFeaturesSheet by remember { mutableStateOf(false) }
    var comingSoonPayload by remember { mutableStateOf<HomeComingSoonPayload?>(null) }
    var selectedDetailTx by remember { mutableStateOf<TransactionEntry?>(null) }

    val reportsTitle = stringResource(R.string.pockets_reports_coming_soon_title)
    val reportsDesc = stringResource(R.string.pockets_reports_coming_soon_body)
    val kursTitle = stringResource(R.string.trx_coming_soon_kurs_title)
    val kursDesc = stringResource(R.string.trx_coming_soon_kurs_desc)
    val billsTitle = stringResource(R.string.home_shortcut_bills)
    val billsDesc = stringResource(R.string.trx_coming_soon_bills_desc)
    val pulsaTitle = stringResource(R.string.home_shortcut_pulsa)
    val pulsaDesc = stringResource(R.string.trx_coming_soon_pulsa_desc)
    val qrisTitle = stringResource(R.string.trx_pill_scan_qris)
    val qrisDesc = stringResource(R.string.trx_coming_soon_qris_desc)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactWidth = maxWidth < 348.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // 1. Header Logo Dompetku + Avatar Inisial
            HomeHeaderBar(
                initials = uiState.userInitials,
                photoUrl = uiState.user?.photoUrl,
                onProfileClick = onProfileClick,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DompetkuDimens.ScreenPaddingH),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when {
                    uiState.isLoading -> {
                        LoadingStateSkeleton()
                    }

                    uiState.loadErrorRes != null && uiState.activePockets.isEmpty() -> {
                        ErrorStateCard(
                            message = stringResource(uiState.loadErrorRes),
                            onRetry = onRetry,
                        )
                    }

                    uiState.activePockets.isEmpty() -> {
                        EmptyState(
                            title = stringResource(R.string.trx_no_pockets_title),
                            subtitle = stringResource(R.string.trx_no_pockets_subtitle),
                            actionLabel = stringResource(R.string.pockets_menu_create),
                            onActionClick = onAddPocketClick,
                        )
                    }

                    else -> {
                        if (uiState.loadErrorRes != null) {
                            ErrorBanner(
                                message = stringResource(uiState.loadErrorRes),
                                modifier = Modifier
                                    .clip(DompetkuRadii.CardSmall)
                                    .pressScaleClickable(
                                        pressedScale = 0.98f,
                                        role = Role.Button,
                                        onClick = onRetry,
                                    ),
                            )
                        }

                        // 2. Kartu Saldo Total (BalanceHeroCard) + 5 Aksi Cepat
                        StaggeredEntrance(index = 0) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .softCardShadow(shape = DompetkuRadii.CardLarge)
                                    .clip(DompetkuRadii.CardLarge)
                                    .background(DompetkuColors.Surface),
                            ) {
                                BalanceHeroCard(
                                    totalBalance = uiState.totalBalance,
                                    hideBalance = uiState.hideBalance,
                                    primaryPocketName = uiState.primaryPocket?.name
                                        ?: stringResource(R.string.auth_default_main_pocket_name),
                                    onToggleHideBalance = onToggleHideBalance,
                                    onPrimaryPocketClick = {
                                        val primaryId = uiState.primaryPocket?.id
                                        if (primaryId != null) {
                                            onPrimaryPocketClick(primaryId)
                                        } else {
                                            onSeeAllPocketsClick()
                                        }
                                    },
                                    onSeeAllPocketsClick = onSeeAllPocketsClick,
                                    isCompactWidth = isCompactWidth,
                                )

                                // 5 Aksi Cepat: Transfer, Dompet, Catat, Laporan, Lainnya
                                HomeQuickActionsRow(
                                    isCompactWidth = isCompactWidth,
                                    onTransferClick = onTransferClick,
                                    onPocketsClick = onSeeAllPocketsClick,
                                    onRecordClick = { showRecordChooserSheet = true },
                                    onReportsClick = {
                                        comingSoonPayload = HomeComingSoonPayload(
                                            title = reportsTitle,
                                            description = reportsDesc,
                                            iconRes = R.drawable.ic_feature_report,
                                            isReports = true,
                                        )
                                    },
                                    onMoreClick = { showMoreFeaturesSheet = true },
                                )
                            }
                        }

                        // 3. Banner Informasi Dompetku (gradasi 2-warna krem -> amber lembut + pola)
                        StaggeredEntrance(index = 1) {
                            HomePromoBannerCard(
                                onClick = onSeeAllPocketsClick,
                                isCompactWidth = isCompactWidth,
                            )
                        }

                        // 4. Kartu Shortcut 4x2 (aktif MVP + Kurs & fitur "Segera hadir")
                        StaggeredEntrance(index = 2) {
                            HomeShortcutCard(
                                isCompactWidth = isCompactWidth,
                                onSeeAllClick = { showMoreFeaturesSheet = true },
                                onIncomeClick = onAddIncomeClick,
                                onExpenseClick = onAddExpenseClick,
                                onLinkProviderClick = onLinkProviderClick,
                                onReportsClick = {
                                    comingSoonPayload = HomeComingSoonPayload(
                                        title = reportsTitle,
                                        description = reportsDesc,
                                        iconRes = R.drawable.ic_feature_report,
                                        isReports = true,
                                    )
                                },
                                onKursClick = {
                                    comingSoonPayload = HomeComingSoonPayload(
                                        title = kursTitle,
                                        description = kursDesc,
                                        iconRes = R.drawable.ic_feature_kurs,
                                    )
                                },
                                onBillsClick = {
                                    comingSoonPayload = HomeComingSoonPayload(
                                        title = billsTitle,
                                        description = billsDesc,
                                        iconRes = R.drawable.ic_feature_bill,
                                    )
                                },
                                onPulsaClick = {
                                    comingSoonPayload = HomeComingSoonPayload(
                                        title = pulsaTitle,
                                        description = pulsaDesc,
                                        iconRes = R.drawable.ic_feature_pulsa,
                                    )
                                },
                                onQrisClick = {
                                    comingSoonPayload = HomeComingSoonPayload(
                                        title = qrisTitle,
                                        description = qrisDesc,
                                        iconRes = R.drawable.ic_feature_qris,
                                    )
                                },
                            )
                        }

                        // 5. Kartu Aktivitas Terbaru (5 transaksi terbaru Firestore + "Lihat Semua")
                        StaggeredEntrance(index = 3) {
                            HomeRecentActivityCard(
                                transactions = uiState.recentTransactions,
                                pocketNames = uiState.pocketNamesMap,
                                onSeeAllClick = onOpenHistoryClick,
                                onTransactionClick = { tx -> selectedDetailTx = tx },
                                onRecordFirstClick = { showRecordChooserSheet = true },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SectionGap))
        }
    }

    // Bottom Sheet Pilih Catat (Pemasukan / Pengeluaran)
    if (showRecordChooserSheet) {
        RecordTypeChooserSheet(
            onDismiss = { showRecordChooserSheet = false },
            onAddExpenseClick = {
                showRecordChooserSheet = false
                onAddExpenseClick()
            },
            onAddIncomeClick = {
                showRecordChooserSheet = false
                onAddIncomeClick()
            },
        )
    }

    // Bottom Sheet Fitur Lainnya (gaya referensi Transaksi - Fitur Lainnya)
    if (showMoreFeaturesSheet) {
        MoreFeaturesBottomSheet(
            onDismiss = { showMoreFeaturesSheet = false },
            onTransferClick = onTransferClick,
            onAddIncomeClick = onAddIncomeClick,
            onAddExpenseClick = onAddExpenseClick,
            onHistoryClick = onOpenHistoryClick,
            onLinkProviderClick = onLinkProviderClick,
            onComingSoonItemClick = { title, desc, iconRes ->
                comingSoonPayload = HomeComingSoonPayload(
                    title = title,
                    description = desc,
                    iconRes = iconRes,
                )
            },
        )
    }

    // Bottom Sheet Segera Hadir (konsisten untuk Laporan sementara, Kurs M10, & layanan luar MVP)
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

    // Bottom Sheet Rincian Transaksi (struk referensi)
    selectedDetailTx?.let { tx ->
        TransactionDetailBottomSheet(
            transaction = tx,
            pocketNames = uiState.pocketNamesMap,
            onDismiss = { selectedDetailTx = null },
        )
    }
}

@Composable
private fun HomeHeaderBar(
    initials: String,
    photoUrl: String?,
    onProfileClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = DompetkuDimens.ScreenPaddingH,
                end = DompetkuDimens.ScreenPaddingH,
                top = 14.dp,
                bottom = 14.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_dompetku_logo),
                contentDescription = stringResource(R.string.cd_dompetku_logo),
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = DompetkuTextStyles.PinTitle.copy(
                    fontSize = 23.sp,
                    lineHeight = 28.sp,
                ),
                color = DompetkuColors.TextHeading,
                maxLines = 1,
            )
        }

        // Avatar inisial / foto Google + chevron kecil menuju Profile
        val profileCd = stringResource(R.string.cd_profile_avatar)
        Row(
            modifier = Modifier
                .clip(DompetkuRadii.Pill)
                .semantics(mergeDescendants = true) { contentDescription = profileCd }
                .pressScaleClickable(
                    pressedScale = 0.93f,
                    role = Role.Button,
                    hapticFeedback = true,
                    onClick = onProfileClick,
                )
                .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(DompetkuColors.AmberSurfaceSoft)
                    .border(
                        width = 1.2.dp,
                        color = DompetkuColors.PrimaryGlowMid,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials,
                    style = DompetkuTextStyles.CardHeader.copy(fontSize = 14.sp),
                    color = DompetkuColors.OnPrimaryDark,
                    maxLines = 1,
                )
                if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                }
            }
            Image(
                painter = painterResource(id = R.drawable.ic_chevron_down),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Kartu Saldo Total utama di Beranda (ARSITEKTUR.md §5 — BalanceHeroCard).
 * Menggunakan gradasi 2-warna amber-emas hangat (#FFB92E -> #EC8400), pola geometris + watermark
 * Dompetku halus di sisi kanan, nominal menghitung naik, ikon mata crossfade, dan chip dompet utama.
 */
@Composable
fun BalanceHeroCard(
    totalBalance: Long,
    hideBalance: Boolean,
    primaryPocketName: String,
    onToggleHideBalance: () -> Unit,
    onPrimaryPocketClick: () -> Unit,
    onSeeAllPocketsClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompactWidth: Boolean = false,
) {
    val heroGradient = Brush.linearGradient(
        colors = listOf(
            DompetkuColors.HeroAmberStart,
            DompetkuColors.HeroAmberEnd,
        ),
        start = Offset.Zero,
        end = Offset(900f, 520f),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(DompetkuRadii.CardLarge)
            .background(heroGradient),
    ) {
        // Pola dot halus + watermark geometris Dompetku di sisi kanan kartu hero
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Busur konsentris & siluet dompet geometris halus (transparan putih)
            val cx = w * 0.88f
            val cy = h * 0.36f
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = h * 0.56f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = h * 0.36f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // Siluet dompet geometris Dompetku
            val walletW = h * 0.44f
            val walletH = h * 0.34f
            val walletLeft = w - walletW - 14.dp.toPx()
            val walletTop = h * 0.18f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.15f),
                topLeft = Offset(walletLeft, walletTop),
                size = Size(walletW, walletH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = 5.dp.toPx(),
                center = Offset(walletLeft + walletW * 0.74f, walletTop + walletH * 0.5f),
            )

            // Micro dot matrix di kiri-bawah agar kartu bertekstur halus
            val step = 12.dp.toPx()
            val dotR = 1.15.dp.toPx()
            for (r in 0 until 3) {
                for (c in 0 until 5) {
                    val alpha = 0.14f * (1f - c / 5f)
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = dotR,
                        center = Offset(16.dp.toPx() + c * step, h - 42.dp.toPx() + r * step),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompactWidth) 14.dp else 18.dp,
                    vertical = 16.dp,
                ),
        ) {
            // Baris 1: "Saldo Total" + ikon mata crossfade
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_total_balance_label),
                    style = DompetkuTextStyles.PillLabel.copy(fontWeight = FontWeight.SemiBold),
                    color = DompetkuColors.OnPrimaryDark.copy(alpha = 0.82f),
                )
                AnimatedEyeToggle(
                    hidden = hideBalance,
                    onToggle = onToggleHideBalance,
                    iconSize = 18.dp,
                    touchTargetSize = 30.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f)),
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Baris 2: Nominal saldo menghitung naik
            HideBalanceText(
                amount = totalBalance,
                hidden = hideBalance,
                style = DompetkuTextStyles.HeroBalance.copy(
                    fontSize = if (isCompactWidth) 23.sp else 27.sp,
                    lineHeight = if (isCompactWidth) 29.sp else 33.sp,
                ),
                color = DompetkuColors.OnPrimaryDark,
                showEyeToggle = false,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Baris 3: Chip Dompet Utama translucent
            Row(
                modifier = Modifier
                    .clip(DompetkuRadii.Pill)
                    .background(Color.White.copy(alpha = 0.36f))
                    .pressScaleClickable(
                        pressedScale = 0.95f,
                        role = Role.Button,
                        hapticFeedback = true,
                        onClick = onPrimaryPocketClick,
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = primaryPocketName,
                    style = DompetkuTextStyles.PocketSubtitle.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    ),
                    color = DompetkuColors.OnPrimaryDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(DompetkuColors.OnPrimaryDark),
                    modifier = Modifier.size(13.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = DompetkuColors.OnPrimaryDark.copy(alpha = 0.14f),
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Baris 4: "Lihat Semua Dompet"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DompetkuRadii.CardSmall)
                    .pressScaleClickable(
                        pressedScale = 0.98f,
                        role = Role.Button,
                        onClick = onSeeAllPocketsClick,
                    )
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_see_all_pockets),
                        style = DompetkuTextStyles.PillLabel.copy(fontSize = 13.5.sp),
                        color = DompetkuColors.OnPrimaryDark,
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_chevron_right),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(DompetkuColors.OnPrimaryDark),
                        modifier = Modifier.size(15.dp),
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(DompetkuColors.OnPrimaryDark.copy(alpha = 0.72f)),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeQuickActionsRow(
    isCompactWidth: Boolean,
    onTransferClick: () -> Unit,
    onPocketsClick: () -> Unit,
    onRecordClick: () -> Unit,
    onReportsClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    val labelSize = when {
        isCompactWidth && fontScale > 1.15f -> 9.2.sp
        isCompactWidth -> 10.sp
        else -> 11.2.sp
    }

    data class QuickActionSpec(
        @param:DrawableRes val iconRes: Int,
        val labelRes: Int,
        val bgColor: Color,
        val comingSoon: Boolean = false,
        val onClick: () -> Unit,
    )

    val actions = listOf(
        QuickActionSpec(R.drawable.ic_feature_transfer, R.string.home_quick_transfer, DompetkuColors.AmberSurfaceSoft, onClick = onTransferClick),
        QuickActionSpec(R.drawable.ic_pocket_main, R.string.home_quick_pockets, DompetkuColors.CardCream, onClick = onPocketsClick),
        QuickActionSpec(R.drawable.ic_feature_income, R.string.home_quick_record, DompetkuColors.IncomeContainer, onClick = onRecordClick),
        QuickActionSpec(R.drawable.ic_feature_report, R.string.home_quick_reports, DompetkuColors.BadgeComingSoonBg, comingSoon = true, onClick = onReportsClick),
        QuickActionSpec(R.drawable.ic_more_dots, R.string.home_quick_more, DompetkuColors.SurfaceInput, onClick = onMoreClick),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isCompactWidth) 8.dp else 12.dp,
                vertical = 14.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        actions.forEach { action ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(DompetkuRadii.CardSmall)
                    .pressScaleClickable(
                        pressedScale = 0.91f,
                        role = Role.Button,
                        hapticFeedback = true,
                        onClick = action.onClick,
                    )
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompactWidth) 42.dp else 48.dp)
                        .clip(DompetkuRadii.CardMedium)
                        .background(action.bgColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = action.iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(if (isCompactWidth) 22.dp else 25.dp),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(action.labelRes),
                    style = DompetkuTextStyles.TileLabel.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = labelSize,
                    ),
                    color = DompetkuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (action.comingSoon) {
                    Spacer(modifier = Modifier.height(2.dp))
                    ComingSoonMicroBadge(isCompact = true)
                }
            }
        }
    }
}

@Composable
private fun HomePromoBannerCard(
    onClick: () -> Unit,
    isCompactWidth: Boolean,
) {
    val bannerGradient = Brush.linearGradient(
        colors = listOf(
            DompetkuColors.BannerCreamStart,
            DompetkuColors.BannerCreamEnd,
        ),
        start = Offset.Zero,
        end = Offset(800f, 260f),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .subtleCardShadow(shape = DompetkuRadii.CardMedium)
            .clip(DompetkuRadii.CardMedium)
            .background(bannerGradient)
            .border(
                width = 1.dp,
                color = DompetkuColors.CardCreamBorder,
                shape = DompetkuRadii.CardMedium,
            )
            .subtleDotPattern(
                dotColor = DompetkuColors.PatternAmber.copy(alpha = 0.14f),
                spacing = 12.dp,
                columns = 6,
                rows = 4,
                alignEnd = true,
            )
            .pressScaleClickable(
                pressedScale = 0.975f,
                role = Role.Button,
                hapticFeedback = true,
                onClick = onClick,
            )
            .padding(
                horizontal = DompetkuDimens.SpaceMd,
                vertical = 14.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_banner_title),
                style = DompetkuTextStyles.CardHeader.copy(
                    fontSize = if (isCompactWidth) 14.sp else 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = DompetkuColors.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_banner_subtitle),
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_banner_cta),
                    style = DompetkuTextStyles.PillLabel,
                    color = DompetkuColors.QuickActionLinkAmber,
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(DompetkuColors.QuickActionLinkAmber),
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Ilustrasi vektor flat-stroke dompet & koin emas buatan sendiri (100% asli Dompetku)
        DompetkuBannerIllustration(
            modifier = Modifier.size(
                width = if (isCompactWidth) 74.dp else 88.dp,
                height = if (isCompactWidth) 72.dp else 84.dp,
            ),
        )
    }
}

@Composable
private fun DompetkuBannerIllustration(modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    val coinFloatOffset = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "banner_coins_float")
        val anim by transition.animateFloat(
            initialValue = -2.4f,
            targetValue = 2.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "coin_bob",
        )
        anim
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val floatPx = coinFloatOffset.dp.toPx()
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Koin melayang kanan-atas
        val coin1Center = Offset(w * 0.66f, h * 0.22f + floatPx)
        drawCircle(color = DompetkuColors.IconActiveHighlight, radius = w * 0.14f, center = coin1Center)
        drawCircle(color = DompetkuColors.IconStroke, radius = w * 0.14f, center = coin1Center, style = stroke)
        drawLine(
            color = DompetkuColors.IconStroke,
            start = Offset(coin1Center.x, coin1Center.y - w * 0.055f),
            end = Offset(coin1Center.x, coin1Center.y + w * 0.055f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Koin melayang kanan-bawah (fase berlawanan)
        val coin2Center = Offset(w * 0.84f, h * 0.66f - floatPx * 0.8f)
        drawCircle(color = DompetkuColors.Primary, radius = w * 0.12f, center = coin2Center)
        drawCircle(color = DompetkuColors.IconStroke, radius = w * 0.12f, center = coin2Center, style = stroke)

        // Koin separuh masuk ke dompet
        val coin3Center = Offset(w * 0.42f, h * 0.34f + floatPx * 0.45f)
        drawCircle(color = DompetkuColors.IconActiveHighlight, radius = w * 0.13f, center = coin3Center)
        drawCircle(color = DompetkuColors.IconStroke, radius = w * 0.13f, center = coin3Center, style = stroke)

        // Badan dompet utama amber
        val bodyLeft = w * 0.08f
        val bodyTop = h * 0.36f
        val bodyW = w * 0.62f
        val bodyH = h * 0.52f
        val bodyCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        drawRoundRect(
            color = DompetkuColors.Primary,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = bodyCorner,
        )
        drawRoundRect(
            color = DompetkuColors.IconStroke,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = bodyCorner,
            style = stroke,
        )

        // Kancing pengait dompet krem
        val claspW = bodyW * 0.36f
        val claspH = bodyH * 0.34f
        val claspLeft = bodyLeft + bodyW - claspW + 4.dp.toPx()
        val claspTop = bodyTop + (bodyH - claspH) / 2f
        drawRoundRect(
            color = DompetkuColors.Surface,
            topLeft = Offset(claspLeft, claspTop),
            size = Size(claspW, claspH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        drawRoundRect(
            color = DompetkuColors.IconStroke,
            topLeft = Offset(claspLeft, claspTop),
            size = Size(claspW, claspH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            style = stroke,
        )
        drawCircle(
            color = DompetkuColors.IconStroke,
            radius = 2.4.dp.toPx(),
            center = Offset(claspLeft + claspW * 0.34f, claspTop + claspH / 2f),
        )

        // Kilau kecil (sparkle) di pojok kiri atas
        val sx = w * 0.16f
        val sy = h * 0.18f
        val sr = 6.dp.toPx()
        val sparkle = Path().apply {
            moveTo(sx, sy - sr)
            quadraticTo(sx, sy, sx + sr, sy)
            quadraticTo(sx, sy, sx, sy + sr)
            quadraticTo(sx, sy, sx - sr, sy)
            quadraticTo(sx, sy, sx, sy - sr)
            close()
        }
        drawPath(sparkle, color = DompetkuColors.Promo)
    }
}

@Composable
private fun HomeShortcutCard(
    isCompactWidth: Boolean,
    onSeeAllClick: () -> Unit,
    onIncomeClick: () -> Unit,
    onExpenseClick: () -> Unit,
    onLinkProviderClick: () -> Unit,
    onReportsClick: () -> Unit,
    onKursClick: () -> Unit,
    onBillsClick: () -> Unit,
    onPulsaClick: () -> Unit,
    onQrisClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softCardShadow(shape = DompetkuRadii.CardMedium)
            .clip(DompetkuRadii.CardMedium)
            .background(DompetkuColors.Surface)
            .subtleDotPattern(columns = 4, rows = 3, alignEnd = true)
            .padding(DompetkuDimens.SpaceMd),
    ) {
        SectionHeader(
            title = stringResource(R.string.home_shortcut_title),
            actionText = stringResource(R.string.action_see_all),
            onActionClick = onSeeAllClick,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Baris 1 (4 kolom): Catat Masuk, Catat Keluar, Hubungkan, Laporan (sementara Segera hadir)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 4.dp else 8.dp),
        ) {
            ShortcutTile(
                iconRes = R.drawable.ic_feature_income,
                label = stringResource(R.string.home_shortcut_income),
                iconBgColor = DompetkuColors.IncomeContainer,
                onClick = onIncomeClick,
                isCompactWidth = isCompactWidth,
                modifier = Modifier.weight(1f),
            )
            ShortcutTile(
                iconRes = R.drawable.ic_feature_expense,
                label = stringResource(R.string.home_shortcut_expense),
                iconBgColor = DompetkuColors.ExpenseContainer,
                onClick = onExpenseClick,
                isCompactWidth = isCompactWidth,
                modifier = Modifier.weight(1f),
            )
            ShortcutTile(
                iconRes = R.drawable.ic_pocket_pay,
                label = stringResource(R.string.home_shortcut_link),
                iconBgColor = DompetkuColors.QuickActionBlueBg,
                onClick = onLinkProviderClick,
                isCompactWidth = isCompactWidth,
                modifier = Modifier.weight(1f),
            )
            ShortcutTile(
                iconRes = R.drawable.ic_feature_report,
                label = stringResource(R.string.home_shortcut_reports),
                iconBgColor = DompetkuColors.AmberSurfaceSoft,
                comingSoon = true,
                onClick = onReportsClick,
                isCompactWidth = isCompactWidth,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Baris 2 (4 kolom): Kurs (M10), Tagihan, Pulsa & Data, QRIS (semua "Segera hadir")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 4.dp else 8.dp),
        ) {
            ShortcutTile(
                iconRes = R.drawable.ic_feature_kurs,
                label = stringResource(R.string.home_shortcut_kurs),
                iconBgColor = DompetkuColors.AmberSurfaceSoft,
                comingSoon = true,
                onClick = onKursClick,
                isCompactWidth = isCompactWidth,
                modifier = Modifier.weight(1f),
            )
            ShortcutTile(
                iconRes = R.drawable.ic_feature_bill,
                label = stringResource(R.string.home_shortcut_bills),
                iconBgColor = DompetkuColors.BadgeComingSoonBg,
                comingSoon = true,
                onClick = onBillsClick,
                isCompactWidth = isCompactWidth,
                modifier = Modifier.weight(1f),
            )
            ShortcutTile(
                iconRes = R.drawable.ic_feature_pulsa,
                label = stringResource(R.string.home_shortcut_pulsa),
                iconBgColor = DompetkuColors.QuickActionBlueBg,
                comingSoon = true,
                onClick = onPulsaClick,
                isCompactWidth = isCompactWidth,
                modifier = Modifier.weight(1f),
            )
            ShortcutTile(
                iconRes = R.drawable.ic_feature_qris,
                label = stringResource(R.string.home_shortcut_qris),
                iconBgColor = DompetkuColors.BadgeComingSoonBg,
                comingSoon = true,
                onClick = onQrisClick,
                isCompactWidth = isCompactWidth,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HomeRecentActivityCard(
    transactions: List<TransactionEntry>,
    pocketNames: Map<String, String>,
    onSeeAllClick: () -> Unit,
    onTransactionClick: (TransactionEntry) -> Unit,
    onRecordFirstClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softCardShadow(shape = DompetkuRadii.CardMedium)
            .clip(DompetkuRadii.CardMedium)
            .background(DompetkuColors.Surface)
            .padding(DompetkuDimens.SpaceMd),
    ) {
        SectionHeader(
            title = stringResource(R.string.home_recent_title),
            actionText = stringResource(R.string.action_see_all),
            onActionClick = onSeeAllClick,
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (transactions.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .subtleDotPattern(columns = 5, rows = 3, alignEnd = true)
                    .padding(vertical = DompetkuDimens.SpaceMd),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_empty_state),
                    contentDescription = stringResource(R.string.cd_empty_illustration),
                    modifier = Modifier.size(52.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.home_recent_empty_title),
                    style = DompetkuTextStyles.CardHeader,
                    color = DompetkuColors.TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_recent_empty_subtitle),
                    style = DompetkuTextStyles.PocketSubtitle,
                    color = DompetkuColors.TextMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(DompetkuRadii.Pill)
                        .background(DompetkuColors.Primary)
                        .pressScaleClickable(
                            role = Role.Button,
                            hapticFeedback = true,
                            onClick = onRecordFirstClick,
                        )
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_recent_empty_cta),
                        style = DompetkuTextStyles.PillLabel,
                        color = DompetkuColors.OnPrimaryDark,
                    )
                }
            }
        } else {
            transactions.forEachIndexed { idx, tx ->
                StaggeredEntrance(index = idx, stepDelayMs = 35, initialOffsetYDp = 8.dp) {
                    TransactionRow(
                        transaction = tx,
                        pocketNames = pocketNames,
                        onClick = { onTransactionClick(tx) },
                        elevated = false,
                    )
                }
                if (idx < transactions.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        color = DompetkuColors.Divider,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordTypeChooserSheet(
    onDismiss: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onAddIncomeClick: () -> Unit,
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
            Text(
                text = stringResource(R.string.home_record_sheet_title),
                style = DompetkuTextStyles.PinTitle,
                color = DompetkuColors.TextHeading,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_record_sheet_subtitle),
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextMuted,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

            RecordChooserRow(
                iconRes = R.drawable.ic_feature_expense,
                iconBg = DompetkuColors.ExpenseContainer,
                title = stringResource(R.string.trx_btn_add_expense),
                subtitle = stringResource(R.string.home_record_expense_desc),
                onClick = onAddExpenseClick,
            )
            Spacer(modifier = Modifier.height(10.dp))
            RecordChooserRow(
                iconRes = R.drawable.ic_feature_income,
                iconBg = DompetkuColors.IncomeContainer,
                title = stringResource(R.string.trx_btn_add_income),
                subtitle = stringResource(R.string.home_record_income_desc),
                onClick = onAddIncomeClick,
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
        }
    }
}

@Composable
private fun RecordChooserRow(
    @DrawableRes iconRes: Int,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DompetkuRadii.CardMedium)
            .background(DompetkuColors.Background)
            .pressScaleClickable(role = Role.Button, hapticFeedback = true, onClick = onClick)
            .padding(DompetkuDimens.SpaceMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = DompetkuTextStyles.CardHeader,
                color = DompetkuColors.TextHeading,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextMuted,
            )
        }
        Image(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun sampleHomeUiState(): HomeUiState {
    val main = Pocket(
        id = "main",
        name = "Dompet Utama",
        type = Pocket.TYPE_MAIN,
        balance = 12_165_045L,
        iconKey = Pocket.ICON_KEY_MAIN,
        primary = true,
    )
    val gopay = Pocket(
        id = "gopay",
        name = "GoPay",
        type = Pocket.TYPE_PROVIDER,
        providerId = "gopay",
        balance = 500_000L,
    )
    return HomeUiState(
        isLoading = false,
        user = AppUser(displayName = "Muhammad Arya Syifa"),
        activePockets = listOf(main, gopay),
        allPocketsMap = mapOf(main.id to main, gopay.id to gopay),
        recentTransactions = listOf(
            TransactionEntry(
                id = "tx1",
                type = TransactionEntry.TYPE_TRANSFER,
                amount = 500_000L,
                pocketId = "main",
                toPocketId = "gopay",
                occurredAt = Timestamp.now(),
            ),
            TransactionEntry(
                id = "tx2",
                type = TransactionEntry.TYPE_EXPENSE,
                amount = 38_000L,
                pocketId = "main",
                categoryKey = "makan",
                note = "Kopi & sarapan",
                occurredAt = Timestamp.now(),
            ),
            TransactionEntry(
                id = "tx3",
                type = TransactionEntry.TYPE_INCOME,
                amount = 2_500_000L,
                pocketId = "main",
                categoryKey = "gaji",
                note = "Proyek desain",
                occurredAt = Timestamp.now(),
            ),
        ),
    )
}

@Preview(showBackground = true, widthDp = 320, heightDp = 720)
@Composable
private fun HomeScreenPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .dompetkuAmbientBackground(),
        ) {
            HomeScreen(
                uiState = sampleHomeUiState(),
                onToggleHideBalance = {},
                onProfileClick = {},
                onPrimaryPocketClick = {},
                onSeeAllPocketsClick = {},
                onAddPocketClick = {},
                onTransferClick = {},
                onAddIncomeClick = {},
                onAddExpenseClick = {},
                onLinkProviderClick = {},
                onOpenHistoryClick = {},
                onRetry = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun HomeScreenPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .dompetkuAmbientBackground(),
        ) {
            HomeScreen(
                uiState = sampleHomeUiState(),
                onToggleHideBalance = {},
                onProfileClick = {},
                onPrimaryPocketClick = {},
                onSeeAllPocketsClick = {},
                onAddPocketClick = {},
                onTransferClick = {},
                onAddIncomeClick = {},
                onAddExpenseClick = {},
                onLinkProviderClick = {},
                onOpenHistoryClick = {},
                onRetry = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun HomeScreenPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .dompetkuAmbientBackground(),
        ) {
            HomeScreen(
                uiState = sampleHomeUiState(),
                onToggleHideBalance = {},
                onProfileClick = {},
                onPrimaryPocketClick = {},
                onSeeAllPocketsClick = {},
                onAddPocketClick = {},
                onTransferClick = {},
                onAddIncomeClick = {},
                onAddExpenseClick = {},
                onLinkProviderClick = {},
                onOpenHistoryClick = {},
                onRetry = {},
            )
        }
    }
}

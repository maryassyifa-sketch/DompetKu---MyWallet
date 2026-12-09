package id.dompetku.dompetku.feature.pockets

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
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
import id.dompetku.dompetku.core.ui.ActionSuccessSheet
import id.dompetku.dompetku.core.ui.ComingSoonBottomSheet
import id.dompetku.dompetku.core.ui.EmptyState
import id.dompetku.dompetku.core.ui.ErrorBanner
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.PrimaryButton
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.core.util.RupiahVisualTransformation
import id.dompetku.dompetku.data.model.Pocket
import kotlin.math.roundToInt

private enum class PickerTab {
    PERSONAL,
    BUSINESS,
}

private enum class PickerWatermarkKind {
    PAY,
    SAVINGS,
    CASH,
    PROVIDER,
    DEPOSIT,
    LOCKED,
    EMERGENCY,
    KIDS,
}

private data class PocketPickerOption(
    val id: String,
    @param:StringRes val tagRes: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val watermark: PickerWatermarkKind,
    val isMvp: Boolean,
    val formTypeArg: String? = null,
    val isLinkProvider: Boolean = false,
)

private val personalPocketOptions = listOf(
    PocketPickerOption(
        id = "pay",
        tagRes = R.string.pocket_picker_tag_personal,
        titleRes = R.string.pocket_picker_opt_pay_title,
        descRes = R.string.pocket_picker_opt_pay_desc,
        watermark = PickerWatermarkKind.PAY,
        isMvp = true,
        formTypeArg = PocketsViewModel.FORM_TYPE_REGULAR,
    ),
    PocketPickerOption(
        id = "savings",
        tagRes = R.string.pocket_picker_tag_personal,
        titleRes = R.string.pocket_picker_opt_savings_title,
        descRes = R.string.pocket_picker_opt_savings_desc,
        watermark = PickerWatermarkKind.SAVINGS,
        isMvp = true,
        formTypeArg = PocketsViewModel.FORM_TYPE_SAVINGS,
    ),
    PocketPickerOption(
        id = "cash",
        tagRes = R.string.pocket_picker_tag_personal,
        titleRes = R.string.pocket_picker_opt_cash_title,
        descRes = R.string.pocket_picker_opt_cash_desc,
        watermark = PickerWatermarkKind.CASH,
        isMvp = true,
        formTypeArg = PocketsViewModel.FORM_TYPE_CASH,
    ),
    PocketPickerOption(
        id = "provider",
        tagRes = R.string.pocket_picker_tag_personal,
        titleRes = R.string.pocket_picker_opt_provider_title,
        descRes = R.string.pocket_picker_opt_provider_desc,
        watermark = PickerWatermarkKind.PROVIDER,
        isMvp = true,
        isLinkProvider = true,
    ),
    PocketPickerOption(
        id = "deposit",
        tagRes = R.string.pocket_picker_tag_personal,
        titleRes = R.string.pocket_picker_opt_deposit_title,
        descRes = R.string.pocket_picker_opt_deposit_desc,
        watermark = PickerWatermarkKind.DEPOSIT,
        isMvp = false,
    ),
    PocketPickerOption(
        id = "locked",
        tagRes = R.string.pocket_picker_tag_personal,
        titleRes = R.string.pocket_picker_opt_locked_title,
        descRes = R.string.pocket_picker_opt_locked_desc,
        watermark = PickerWatermarkKind.LOCKED,
        isMvp = false,
    ),
    PocketPickerOption(
        id = "emergency",
        tagRes = R.string.pocket_picker_tag_personal,
        titleRes = R.string.pocket_picker_opt_emergency_title,
        descRes = R.string.pocket_picker_opt_emergency_desc,
        watermark = PickerWatermarkKind.EMERGENCY,
        isMvp = false,
    ),
    PocketPickerOption(
        id = "kids",
        tagRes = R.string.pocket_picker_tag_family,
        titleRes = R.string.pocket_picker_opt_kids_title,
        descRes = R.string.pocket_picker_opt_kids_desc,
        watermark = PickerWatermarkKind.KIDS,
        isMvp = false,
    ),
)

/**
 * Layar "Buat Dompet Baru" (`pockets/new`) meniru referensi "Buat Kantong Baru":
 * - Top bar: tombol ←, judul "Buat Dompet Baru", tombol ? lingkaran amber.
 * - Pertanyaan besar: "Untuk apa kamu ingin menggunakan Dompet ini?"
 * - Chip Pribadi / Bisnis + grid 2 kolom kartu putih ber-watermark halus.
 * - 4 opsi MVP aktif mengarah ke halaman form masing-masing; 4 opsi di luar MVP menampilkan
 *   badge & bottom sheet "Segera hadir" yang konsisten.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePocketPickerScreen(
    onBackClick: () -> Unit,
    onSelectFormType: (String) -> Unit,
    onSelectLinkProvider: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    var selectedTab by rememberSaveable { mutableStateOf(PickerTab.PERSONAL) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var comingSoonOption by remember { mutableStateOf<PocketPickerOption?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Bar sesuai referensi "Buat Kantong Baru"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = DompetkuDimens.SpaceXs,
                    vertical = DompetkuDimens.SpaceXs,
                ),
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
                text = stringResource(R.string.pocket_picker_title),
                style = DompetkuTextStyles.SectionTitle,
                color = DompetkuColors.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Box(
                modifier = Modifier
                    .size(DompetkuDimens.IconButtonTouchTarget)
                    .clip(CircleShape)
                    .pressScaleClickable(
                        role = Role.Button,
                        onClick = { showHelpSheet = true },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(DompetkuColors.Primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "?",
                        style = DompetkuTextStyles.CardHeader,
                        color = DompetkuColors.OnPrimaryDark,
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DompetkuDimens.ScreenPaddingH,
                end = DompetkuDimens.ScreenPaddingH,
                top = DompetkuDimens.SpaceSm,
                bottom = DompetkuDimens.SpaceXl,
            ),
            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceSm),
            verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceSm),
        ) {
            item(
                key = "picker_heading",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.pocket_picker_heading),
                        style = DompetkuTextStyles.AuthTitle.copy(fontSize = 24.sp, lineHeight = 31.sp),
                        color = DompetkuColors.TextHeading,
                    )
                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PickerFilterChip(
                            label = stringResource(R.string.pocket_picker_tab_personal),
                            selected = selectedTab == PickerTab.PERSONAL,
                            onClick = { selectedTab = PickerTab.PERSONAL },
                        )
                        PickerFilterChip(
                            label = stringResource(R.string.pocket_picker_tab_business),
                            selected = selectedTab == PickerTab.BUSINESS,
                            onClick = { selectedTab = PickerTab.BUSINESS },
                        )
                    }
                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                }
            }

            if (selectedTab == PickerTab.PERSONAL) {
                items(
                    items = personalPocketOptions,
                    key = { it.id },
                ) { option ->
                    PocketPickerCard(
                        option = option,
                        onClick = {
                            when {
                                option.isLinkProvider -> onSelectLinkProvider()
                                option.isMvp && option.formTypeArg != null -> onSelectFormType(option.formTypeArg)
                                else -> comingSoonOption = option
                            }
                        },
                    )
                }
            } else {
                item(
                    key = "business_coming_soon",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                            }
                        },
                        label = "picker_business_content",
                    ) { tab ->
                        if (tab == PickerTab.BUSINESS) {
                            EmptyState(
                                title = stringResource(R.string.pocket_picker_business_title),
                                subtitle = stringResource(R.string.pocket_picker_business_desc),
                                actionLabel = stringResource(R.string.pocket_picker_tab_personal),
                                onActionClick = { selectedTab = PickerTab.PERSONAL },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHelpSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHelpSheet = false },
            sheetState = sheetState,
            containerColor = DompetkuColors.Surface,
            shape = DompetkuRadii.BottomSheetTop,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = DompetkuDimens.SpaceXl, vertical = DompetkuDimens.SpaceMd),
            ) {
                Text(
                    text = stringResource(R.string.pocket_picker_help_title),
                    style = DompetkuTextStyles.PinTitle,
                    color = DompetkuColors.TextHeading,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                Text(
                    text = stringResource(R.string.pocket_picker_help_body),
                    style = DompetkuTextStyles.InputBody,
                    color = DompetkuColors.TextMuted,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
                PrimaryButton(
                    text = stringResource(R.string.action_understood),
                    onClick = { showHelpSheet = false },
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
            }
        }
    }

    comingSoonOption?.let { option ->
        val title = stringResource(option.titleRes)
        ComingSoonBottomSheet(
            title = title,
            description = stringResource(R.string.pocket_picker_coming_soon_desc, title),
            onDismiss = { comingSoonOption = null },
        )
    }
}

@Composable
private fun PickerFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) DompetkuColors.SurfaceInput else Color.Transparent,
        animationSpec = tween(if (reduceMotion) 0 else 160),
        label = "picker_chip_bg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) DompetkuColors.TextHeading else DompetkuColors.TextSecondary,
        animationSpec = tween(if (reduceMotion) 0 else 160),
        label = "picker_chip_text",
    )
    Box(
        modifier = Modifier
            .heightIn(min = DompetkuDimens.FilterChipHeight)
            .clip(DompetkuRadii.Pill)
            .background(bgColor)
            .pressScaleClickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = DompetkuDimens.SpaceMd, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = DompetkuTextStyles.InputBody.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun PocketPickerCard(
    option: PocketPickerOption,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = DompetkuDimens.PocketPickerCardMinHeight)
            .softCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(role = Role.Button, onClick = onClick),
    ) {
        // Watermark geometris lembut di pojok kanan-bawah (meniru kartu referensi Buat Kantong Baru)
        PickerCardWatermark(
            kind = option.watermark,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(84.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DompetkuDimens.SpaceMd),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(option.tagRes),
                    style = DompetkuTextStyles.PocketSubtitle.copy(fontWeight = FontWeight.Medium),
                    color = DompetkuColors.CategoryTagPlum,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!option.isMvp) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(DompetkuRadii.Pill)
                            .background(DompetkuColors.BadgeComingSoonBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.badge_coming_soon),
                            style = DompetkuTextStyles.BadgeMicro,
                            color = DompetkuColors.BadgeComingSoonText,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))

            Text(
                text = stringResource(option.titleRes),
                style = DompetkuTextStyles.CardHeader.copy(fontWeight = FontWeight.ExtraBold),
                color = DompetkuColors.TextHeading,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(option.descRes),
                style = DompetkuTextStyles.PocketSubtitle.copy(lineHeight = 16.sp),
                color = DompetkuColors.TextMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PickerCardWatermark(
    kind: PickerWatermarkKind,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        val tint = DompetkuColors.WatermarkLight
        val w = size.width
        val h = size.height
        when (kind) {
            PickerWatermarkKind.PAY, PickerWatermarkKind.CASH -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.28f),
                    size = Size(w * 0.78f, h * 0.54f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = stroke,
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.14f,
                    center = Offset(w * 0.55f, h * 0.55f),
                    style = stroke,
                )
            }

            PickerWatermarkKind.SAVINGS, PickerWatermarkKind.DEPOSIT -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.22f),
                    size = Size(w * 0.68f, h * 0.68f),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = stroke,
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.16f,
                    center = Offset(w * 0.54f, h * 0.56f),
                    style = stroke,
                )
            }

            PickerWatermarkKind.PROVIDER -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.22f,
                    center = Offset(w * 0.42f, h * 0.55f),
                    style = stroke,
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.22f,
                    center = Offset(w * 0.68f, h * 0.55f),
                    style = stroke,
                )
            }

            PickerWatermarkKind.LOCKED -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.24f, h * 0.44f),
                    size = Size(w * 0.58f, h * 0.46f),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.34f, h * 0.20f),
                    size = Size(w * 0.38f, h * 0.44f),
                    style = stroke,
                )
            }

            PickerWatermarkKind.EMERGENCY, PickerWatermarkKind.KIDS -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.32f,
                    center = Offset(w * 0.58f, h * 0.60f),
                    style = stroke,
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.14f,
                    center = Offset(w * 0.58f, h * 0.60f),
                    style = stroke,
                )
            }
        }
    }
}

private data class PocketIconChoice(
    val key: String,
    @param:DrawableRes val drawableRes: Int,
)

private val pocketIconChoices = listOf(
    PocketIconChoice("ic_pocket_pay", R.drawable.ic_pocket_pay),
    PocketIconChoice("ic_pocket_savings", R.drawable.ic_pocket_savings),
    PocketIconChoice("ic_pocket_cash", R.drawable.ic_pocket_cash),
    PocketIconChoice("ic_pocket_main", R.drawable.ic_pocket_main),
    PocketIconChoice("ic_pocket_goal", R.drawable.ic_pocket_goal),
    PocketIconChoice("ic_pocket_travel", R.drawable.ic_pocket_travel),
)

/**
 * Halaman form buat dompet baru (`pockets/form/{type}`) maupun ubah dompet (`pockets/edit/{id}`).
 */
@Composable
fun PocketFormScreen(
    uiState: PocketsUiState,
    formTypeArg: String,
    editPocketId: String?,
    onBackClick: () -> Unit,
    onCreatePocket: (
        name: String,
        formTypeArg: String,
        iconKey: String,
        accountLabel: String,
        balanceDigits: String,
        successTitle: String,
        successSubtitle: String,
    ) -> Unit,
    onUpdatePocket: (
        pocketId: String,
        name: String,
        iconKey: String,
        accountLabel: String,
        successTitle: String,
        successSubtitle: String,
    ) -> Unit,
    onSuccessDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEditMode = !editPocketId.isNullOrBlank()
    val existingPocket = remember(editPocketId, uiState.activePockets, uiState.archivedPockets) {
        editPocketId?.let { uiState.findPocketById(it) }
    }

    val defaultIconKey = remember(formTypeArg, existingPocket?.iconKey) {
        existingPocket?.iconKey?.takeIf { it.isNotBlank() } ?: when (formTypeArg) {
            PocketsViewModel.FORM_TYPE_SAVINGS -> "ic_pocket_savings"
            PocketsViewModel.FORM_TYPE_CASH -> "ic_pocket_cash"
            else -> "ic_pocket_pay"
        }
    }

    var pocketName by rememberSaveable(editPocketId) {
        mutableStateOf(existingPocket?.name.orEmpty())
    }
    var accountLabel by rememberSaveable(editPocketId) {
        mutableStateOf(existingPocket?.accountLabel.orEmpty())
    }
    var balanceDigits by rememberSaveable(editPocketId) { mutableStateOf("") }
    var selectedIconKey by rememberSaveable(editPocketId, formTypeArg) {
        mutableStateOf(defaultIconKey)
    }
    var nameFocused by remember { mutableStateOf(false) }
    var labelFocused by remember { mutableStateOf(false) }
    var balanceFocused by remember { mutableStateOf(false) }

    // Sinkronkan field saat existingPocket baru selesai dimuat di mode edit.
    LaunchedEffect(existingPocket?.id) {
        if (isEditMode && existingPocket != null && pocketName.isEmpty()) {
            pocketName = existingPocket.name
            accountLabel = existingPocket.accountLabel.orEmpty()
            if (existingPocket.iconKey.isNotBlank()) {
                selectedIconKey = existingPocket.iconKey
            }
        }
    }

    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(uiState.formShakeTrigger) {
        if (uiState.formShakeTrigger > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (!reduceMotion) {
                listOf(-14f, 14f, -10f, 10f, -4f, 0f).forEach { target ->
                    shakeOffset.animateTo(target, tween(45))
                }
            }
        }
    }

    val screenTitle = when {
        isEditMode -> stringResource(R.string.pocket_form_edit_title)
        formTypeArg == PocketsViewModel.FORM_TYPE_SAVINGS -> stringResource(R.string.pocket_form_create_title_savings)
        formTypeArg == PocketsViewModel.FORM_TYPE_CASH -> stringResource(R.string.pocket_form_create_title_cash)
        else -> stringResource(R.string.pocket_form_create_title_pay)
    }

    val successTitle = stringResource(
        if (isEditMode) R.string.pocket_form_edit_success_title else R.string.pocket_form_success_title,
    )
    val successSubtitle = stringResource(
        if (isEditMode) R.string.pocket_form_edit_success_subtitle else R.string.pocket_form_success_subtitle,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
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
                text = screenTitle,
                style = DompetkuTextStyles.SectionTitle,
                color = DompetkuColors.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isEditMode && uiState.isLoading && existingPocket == null) {
            Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                LoadingStateSkeleton()
            }
        } else if (isEditMode && existingPocket == null) {
            Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                EmptyState(
                    title = stringResource(R.string.pocket_detail_not_found_title),
                    subtitle = stringResource(R.string.pocket_detail_not_found_subtitle),
                    actionLabel = stringResource(R.string.cd_back),
                    onActionClick = onBackClick,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = DompetkuDimens.ScreenPaddingH),
                verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceMd),
            ) {
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXxs))

                // Pemilih Ikon Dompet (hanya untuk non-provider)
                if (existingPocket?.type != Pocket.TYPE_PROVIDER) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .softCardShadow(shape = DompetkuRadii.CardLarge)
                            .clip(DompetkuRadii.CardLarge)
                            .background(DompetkuColors.Surface)
                            .padding(DompetkuDimens.SpaceMd),
                    ) {
                        Text(
                            text = stringResource(R.string.pocket_form_icon_label),
                            style = DompetkuTextStyles.CardHeader,
                            color = DompetkuColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                        ) {
                            pocketIconChoices.forEach { choice ->
                                val selected = selectedIconKey == choice.key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .clip(DompetkuRadii.CardSmall)
                                        .background(
                                            if (selected) DompetkuColors.AmberSurfaceSoft else DompetkuColors.Background,
                                        )
                                        .border(
                                            width = if (selected) DompetkuDimens.BorderWidthStrong else DompetkuDimens.BorderWidthThin,
                                            color = if (selected) DompetkuColors.Primary else DompetkuColors.Divider,
                                            shape = DompetkuRadii.CardSmall,
                                        )
                                        .pressScaleClickable(
                                            role = Role.RadioButton,
                                            onClick = { selectedIconKey = choice.key },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        painter = painterResource(id = choice.drawableRes),
                                        contentDescription = choice.key,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Kartu Input Detail Dompet
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                        .softCardShadow(shape = DompetkuRadii.CardLarge)
                        .clip(DompetkuRadii.CardLarge)
                        .background(DompetkuColors.Surface)
                        .padding(DompetkuDimens.SpaceLg),
                    verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceMd),
                ) {
                    // Nama Dompet
                    Column {
                        Text(
                            text = stringResource(R.string.pocket_form_name_label),
                            style = DompetkuTextStyles.PocketBalance,
                            color = DompetkuColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                        StyledTextFieldBox(
                            focused = nameFocused,
                            isError = uiState.formErrorRes == R.string.pocket_form_error_name_empty ||
                                uiState.formErrorRes == R.string.pocket_form_error_name_too_long,
                        ) {
                            BasicTextField(
                                value = pocketName,
                                onValueChange = { pocketName = it.take(PocketsViewModel.MAX_POCKET_NAME_LENGTH) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { nameFocused = it.isFocused },
                                singleLine = true,
                                textStyle = DompetkuTextStyles.InputBody.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = DompetkuColors.TextHeading,
                                ),
                                cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next,
                                ),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (pocketName.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.pocket_form_name_hint),
                                                style = DompetkuTextStyles.InputBody,
                                                color = DompetkuColors.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                        }
                    }

                    // Label opsional
                    Column {
                        Text(
                            text = stringResource(R.string.pocket_form_account_label),
                            style = DompetkuTextStyles.PocketBalance,
                            color = DompetkuColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                        StyledTextFieldBox(focused = labelFocused, isError = false) {
                            BasicTextField(
                                value = accountLabel,
                                onValueChange = { accountLabel = it.take(32) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { labelFocused = it.isFocused },
                                singleLine = true,
                                textStyle = DompetkuTextStyles.InputBody.copy(color = DompetkuColors.TextHeading),
                                cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (accountLabel.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.pocket_form_account_hint),
                                                style = DompetkuTextStyles.InputBody,
                                                color = DompetkuColors.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                        }
                    }

                    // Saldo Awal (hanya saat buat dompet baru)
                    if (!isEditMode) {
                        Column {
                            Text(
                                text = stringResource(R.string.pocket_form_balance_label),
                                style = DompetkuTextStyles.PocketBalance,
                                color = DompetkuColors.TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                            StyledTextFieldBox(focused = balanceFocused, isError = false) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.trx_amount_prefix),
                                        style = DompetkuTextStyles.CardHeader,
                                        color = DompetkuColors.TextMuted,
                                    )
                                    Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
                                    BasicTextField(
                                        value = balanceDigits,
                                        onValueChange = { balanceDigits = RupiahFormat.sanitizeInputDigits(it) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .onFocusChanged { balanceFocused = it.isFocused },
                                        singleLine = true,
                                        textStyle = DompetkuTextStyles.CardHeader.copy(
                                            fontFeatureSettings = "tnum",
                                            color = DompetkuColors.TextHeading,
                                        ),
                                        cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                                        visualTransformation = remember { RupiahVisualTransformation() },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done,
                                        ),
                                        decorationBox = { inner ->
                                            Box(contentAlignment = Alignment.CenterStart) {
                                                if (balanceDigits.isEmpty()) {
                                                    Text(
                                                        text = stringResource(R.string.trx_amount_hint),
                                                        style = DompetkuTextStyles.CardHeader,
                                                        color = DompetkuColors.TextSecondary,
                                                    )
                                                }
                                                inner()
                                            }
                                        },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.pocket_form_balance_helper),
                                style = DompetkuTextStyles.PocketSubtitle,
                                color = DompetkuColors.TextSecondary,
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = uiState.formErrorRes != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    uiState.formErrorRes?.let { errorRes ->
                        ErrorBanner(message = stringResource(errorRes))
                    }
                }

                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
            }

            // Tombol Simpan Sticky Bawah
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DompetkuColors.Background)
                    .padding(
                        horizontal = DompetkuDimens.ScreenPaddingH,
                        vertical = DompetkuDimens.SpaceMd,
                    ),
            ) {
                PrimaryButton(
                    text = stringResource(
                        if (isEditMode) R.string.pocket_form_update_btn else R.string.pocket_form_save_btn,
                    ),
                    onClick = {
                        val targetId = editPocketId?.takeIf { it.isNotBlank() }
                        if (targetId != null) {
                            onUpdatePocket(
                                targetId,
                                pocketName,
                                selectedIconKey,
                                accountLabel,
                                successTitle,
                                successSubtitle,
                            )
                        } else {
                            onCreatePocket(
                                pocketName,
                                formTypeArg,
                                selectedIconKey,
                                accountLabel,
                                balanceDigits,
                                successTitle,
                                successSubtitle,
                            )
                        }
                    },
                    loading = uiState.isSubmittingForm,
                    success = uiState.formSubmitSucceeded,
                )
            }
        }
    }

    uiState.savedSuccess?.let { saved ->
        ActionSuccessSheet(
            title = saved.title,
            subtitle = saved.subtitle,
            details = buildList {
                add(stringResource(R.string.summary_label_pocket) to saved.pocketName)
                if (!saved.isEdit) {
                    add(stringResource(R.string.summary_label_initial_balance) to RupiahFormat.format(saved.initialBalance))
                    add(stringResource(R.string.summary_label_sync_mode) to stringResource(R.string.pocket_subtitle_manual))
                }
            },
            primaryButtonText = stringResource(R.string.action_done),
            onPrimaryClick = onSuccessDismissed,
            onDismiss = onSuccessDismissed,
        )
    }
}

@Composable
internal fun StyledTextFieldBox(
    focused: Boolean,
    isError: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val borderColor = when {
        isError -> DompetkuColors.Expense
        focused -> DompetkuColors.Primary
        else -> DompetkuColors.SurfaceInput
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DompetkuDimens.InputHeight)
            .clip(DompetkuRadii.InputField)
            .background(if (focused) DompetkuColors.Surface else DompetkuColors.SurfaceInput)
            .border(
                width = DompetkuDimens.BorderWidthFocus,
                color = borderColor,
                shape = DompetkuRadii.InputField,
            )
            .padding(horizontal = DompetkuDimens.SpaceMd, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 680)
@Composable
private fun CreatePocketPickerPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        CreatePocketPickerScreen(
            onBackClick = {},
            onSelectFormType = {},
            onSelectLinkProvider = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun CreatePocketPickerPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        CreatePocketPickerScreen(
            onBackClick = {},
            onSelectFormType = {},
            onSelectLinkProvider = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun PocketFormPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        PocketFormScreen(
            uiState = PocketsUiState(isLoading = false),
            formTypeArg = PocketsViewModel.FORM_TYPE_SAVINGS,
            editPocketId = null,
            onBackClick = {},
            onCreatePocket = { _, _, _, _, _, _, _ -> },
            onUpdatePocket = { _, _, _, _, _, _ -> },
            onSuccessDismissed = {},
        )
    }
}

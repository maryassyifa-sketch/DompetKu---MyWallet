package id.dompetku.dompetku.feature.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import id.dompetku.dompetku.core.ui.EmptyState
import id.dompetku.dompetku.core.ui.ErrorBanner
import id.dompetku.dompetku.core.ui.ErrorStateCard
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.PocketAvatar
import id.dompetku.dompetku.core.ui.PrimaryButton
import id.dompetku.dompetku.core.ui.SecondaryPillButton
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.core.util.RupiahVisualTransformation
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.feature.pockets.StyledTextFieldBox
import kotlin.math.roundToInt

private enum class TransferPickerTarget {
    FROM,
    TO,
}

/**
 * Layar Transfer Antar Dompet (`transactions/transfer?fromPocketId={fromPocketId}`):
 * - Kartu pasangan Dari Dompet -> Ke Dompet dengan tombol tukar (⇅) berotasi 180°.
 * - Input nominal Rupiah live + chip "Semua Saldo" & nominal cepat.
 * - Pratinjau dampak saldo kedua dompet secara real-time.
 * - Bottom Sheet Konfirmasi sebelum eksekusi `db.runTransaction` atomik + Bottom Sheet Centang Sukses.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferScreen(
    initialFromPocketId: String?,
    uiState: TransactionsUiState,
    onBackClick: () -> Unit,
    onClearError: () -> Unit,
    onValidateForConfirm: (
        fromPocketId: String?,
        toPocketId: String?,
        amountDigits: String,
        note: String,
    ) -> Boolean,
    onConfirmTransfer: (
        fromPocketId: String?,
        toPocketId: String?,
        amountDigits: String,
        note: String,
    ) -> Unit,
    onSuccessDone: () -> Unit,
    onTransferAgain: () -> Unit,
    onCreatePocketClick: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var fromPocketId by rememberSaveable(initialFromPocketId) { mutableStateOf(initialFromPocketId) }
    var toPocketId by rememberSaveable { mutableStateOf<String?>(null) }
    var amountDigits by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var noteFocused by remember { mutableStateOf(false) }

    var pickerTarget by remember { mutableStateOf<TransferPickerTarget?>(null) }
    var showConfirmSheet by remember { mutableStateOf(false) }
    var swapTurns by remember { mutableIntStateOf(0) }

    // Pilih dompet asal & tujuan awal yang berbeda secara otomatis
    LaunchedEffect(uiState.activePockets) {
        if (uiState.activePockets.size >= 2) {
            val fromValid = fromPocketId != null && uiState.activePockets.any { it.id == fromPocketId }
            if (!fromValid) {
                fromPocketId = uiState.activePockets.firstOrNull { it.primary }?.id
                    ?: uiState.activePockets.first().id
            }
            val toValid = toPocketId != null &&
                toPocketId != fromPocketId &&
                uiState.activePockets.any { it.id == toPocketId }
            if (!toValid) {
                toPocketId = uiState.activePockets.firstOrNull { it.id != fromPocketId }?.id
            }
        }
    }

    // Tutup sheet konfirmasi otomatis saat transaksi berhasil disimpan
    LaunchedEffect(uiState.savedReceipt?.transactionId) {
        if (uiState.savedReceipt != null) {
            showConfirmSheet = false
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

    val swapRotation by animateFloatAsState(
        targetValue = if (reduceMotion) 0f else swapTurns * 180f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "transfer_swap_rotation",
    )

    val fromPocket = remember(fromPocketId, uiState.activePockets) {
        uiState.activePockets.firstOrNull { it.id == fromPocketId }
    }
    val toPocket = remember(toPocketId, uiState.activePockets) {
        uiState.activePockets.firstOrNull { it.id == toPocketId }
    }
    val parsedAmount = RupiahFormat.parseToLong(amountDigits)
    val isSamePocket = fromPocketId != null && fromPocketId == toPocketId
    val isInsufficient = fromPocket != null && parsedAmount > fromPocket.balance

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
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
                text = stringResource(R.string.transfer_title),
                style = DompetkuTextStyles.SectionTitle,
                color = DompetkuColors.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        when {
            uiState.isLoading && uiState.activePockets.isEmpty() -> {
                Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                    LoadingStateSkeleton()
                }
            }

            uiState.loadErrorRes != null && uiState.activePockets.isEmpty() -> {
                Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                    ErrorStateCard(
                        message = stringResource(uiState.loadErrorRes),
                        onRetry = onRetryLoad,
                    )
                }
            }

            uiState.activePockets.size < 2 -> {
                Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                    EmptyState(
                        title = stringResource(R.string.transfer_error_need_two_pockets_title),
                        subtitle = stringResource(R.string.transfer_error_need_two_pockets_subtitle),
                        actionLabel = stringResource(R.string.pockets_menu_create),
                        onActionClick = onCreatePocketClick,
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = DompetkuDimens.ScreenPaddingH),
                    verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceMd),
                ) {
                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXxs))

                    // 1. Kartu Pasangan Dari -> Ke + Tombol Tukar Mengambang (⇅)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceSm)) {
                            TransferPocketCard(
                                label = stringResource(R.string.transfer_from_label),
                                pocket = fromPocket,
                                onClick = { pickerTarget = TransferPickerTarget.FROM },
                            )
                            TransferPocketCard(
                                label = stringResource(R.string.transfer_to_label),
                                pocket = toPocket,
                                onClick = { pickerTarget = TransferPickerTarget.TO },
                            )
                        }

                        // Tombol Tukar ⇅ di tengah
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = DompetkuDimens.SpaceMd)
                                .size(44.dp)
                                .softCardShadow(shape = CircleShape)
                                .clip(CircleShape)
                                .background(DompetkuColors.Primary)
                                .pressScaleClickable(
                                    role = Role.Button,
                                    enabled = !uiState.isSubmitting,
                                    onClick = {
                                        val prevFrom = fromPocketId
                                        fromPocketId = toPocketId
                                        toPocketId = prevFrom
                                        swapTurns += 1
                                        onClearError()
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_swap_vertical),
                                contentDescription = stringResource(R.string.cd_swap_pockets),
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = swapRotation },
                            )
                        }
                    }

                    // 2. Hero Input Nominal + "Semua Saldo" & Chip Cepat
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .softCardShadow(shape = DompetkuRadii.CardLarge)
                            .clip(DompetkuRadii.CardLarge)
                            .background(DompetkuColors.Surface)
                            .padding(DompetkuDimens.SpaceLg),
                    ) {
                        Text(
                            text = stringResource(R.string.trx_amount_label),
                            style = DompetkuTextStyles.PocketSubtitle,
                            color = DompetkuColors.TextMuted,
                        )
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.trx_amount_prefix),
                                style = DompetkuTextStyles.PinTitle,
                                color = if (isInsufficient) DompetkuColors.Expense else DompetkuColors.TextHeading,
                            )
                            Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
                            BasicTextField(
                                value = amountDigits,
                                onValueChange = {
                                    amountDigits = RupiahFormat.sanitizeInputDigits(it)
                                    onClearError()
                                },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                enabled = !uiState.isSubmitting,
                                textStyle = DompetkuTextStyles.ScreenTitle.copy(
                                    fontSize = 30.sp,
                                    color = if (isInsufficient) DompetkuColors.Expense else DompetkuColors.TextHeading,
                                    fontFeatureSettings = "tnum",
                                ),
                                cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                                visualTransformation = remember { RupiahVisualTransformation() },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (amountDigits.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.trx_amount_hint),
                                                style = DompetkuTextStyles.ScreenTitle.copy(fontSize = 30.sp),
                                                color = DompetkuColors.BorderSubtle,
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                        }

                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                        ) {
                            if (fromPocket != null && fromPocket.balance > 0L) {
                                Box(
                                    modifier = Modifier
                                        .clip(DompetkuRadii.Pill)
                                        .background(DompetkuColors.AmberSurfaceSoft)
                                        .pressScaleClickable(
                                            role = Role.Button,
                                            enabled = !uiState.isSubmitting,
                                            onClick = {
                                                amountDigits = fromPocket.balance.toString()
                                                onClearError()
                                            },
                                        )
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.trx_chip_all_balance),
                                        style = DompetkuTextStyles.TileLabel,
                                        color = DompetkuColors.OnPrimaryDark,
                                    )
                                }
                            }
                            listOf(
                                R.string.trx_chip_50k to 50_000L,
                                R.string.trx_chip_100k to 100_000L,
                                R.string.trx_chip_500k to 500_000L,
                            ).forEach { (labelRes, delta) ->
                                Box(
                                    modifier = Modifier
                                        .clip(DompetkuRadii.Pill)
                                        .background(DompetkuColors.SurfaceInput)
                                        .pressScaleClickable(
                                            role = Role.Button,
                                            enabled = !uiState.isSubmitting,
                                            onClick = {
                                                val next = (parsedAmount + delta).coerceAtMost(RupiahFormat.MAX_AMOUNT)
                                                amountDigits = next.toString()
                                                onClearError()
                                            },
                                        )
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = DompetkuTextStyles.TileLabel,
                                        color = DompetkuColors.TextPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // 3. Pratinjau Dampak Saldo Kedua Dompet
                    if (fromPocket != null && toPocket != null && parsedAmount > 0L) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DompetkuRadii.CardMedium)
                                .background(
                                    if (isInsufficient || isSamePocket) {
                                        DompetkuColors.ExpenseContainer
                                    } else {
                                        DompetkuColors.CardCream
                                    },
                                )
                                .padding(DompetkuDimens.SpaceMd),
                            verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                        ) {
                            if (isSamePocket) {
                                Text(
                                    text = stringResource(R.string.transfer_error_same_pocket),
                                    style = DompetkuTextStyles.PocketBalance,
                                    color = DompetkuColors.Expense,
                                )
                            } else if (isInsufficient) {
                                Text(
                                    text = stringResource(
                                        R.string.trx_error_insufficient_balance,
                                        fromPocket.name,
                                        RupiahFormat.format(fromPocket.balance),
                                    ),
                                    style = DompetkuTextStyles.PocketBalance,
                                    color = DompetkuColors.Expense,
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.transfer_preview_title),
                                    style = DompetkuTextStyles.PillLabel,
                                    color = DompetkuColors.OnPrimaryDark,
                                )
                                PreviewBalanceLine(
                                    name = fromPocket.name,
                                    afterBalance = RupiahFormat.format(fromPocket.balance - parsedAmount),
                                    isDecrease = true,
                                )
                                PreviewBalanceLine(
                                    name = toPocket.name,
                                    afterBalance = RupiahFormat.format(toPocket.balance + parsedAmount),
                                    isDecrease = false,
                                )
                            }
                        }
                    }

                    // 4. Catatan Opsional
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .softCardShadow(shape = DompetkuRadii.CardLarge)
                            .clip(DompetkuRadii.CardLarge)
                            .background(DompetkuColors.Surface)
                            .padding(DompetkuDimens.SpaceMd),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.trx_note_label),
                                style = DompetkuTextStyles.PocketBalance,
                                color = DompetkuColors.TextPrimary,
                            )
                            Text(
                                text = stringResource(R.string.trx_note_counter, note.length),
                                style = DompetkuTextStyles.PocketSubtitle,
                                color = DompetkuColors.TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                        StyledTextFieldBox(focused = noteFocused, isError = false) {
                            BasicTextField(
                                value = note,
                                onValueChange = { note = it.take(TransactionEntry.MAX_NOTE_LENGTH) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { noteFocused = it.isFocused },
                                singleLine = true,
                                enabled = !uiState.isSubmitting,
                                textStyle = DompetkuTextStyles.InputBody.copy(color = DompetkuColors.TextPrimary),
                                cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (note.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.trx_note_hint),
                                                style = DompetkuTextStyles.InputBody,
                                                color = DompetkuColors.TextSecondary,
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = uiState.formErrorRes != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        uiState.formErrorRes?.let { errorRes ->
                            val message = if (errorRes == R.string.trx_error_insufficient_balance &&
                                uiState.formErrorPocketName != null &&
                                uiState.formErrorAvailableFormatted != null
                            ) {
                                stringResource(
                                    errorRes,
                                    uiState.formErrorPocketName,
                                    uiState.formErrorAvailableFormatted,
                                )
                            } else {
                                stringResource(errorRes)
                            }
                            ErrorBanner(message = message)
                        }
                    }

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                }

                // Tombol Lanjutkan Transfer -> Bottom Sheet Konfirmasi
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
                        text = stringResource(R.string.transfer_continue_btn),
                        onClick = {
                            if (onValidateForConfirm(fromPocketId, toPocketId, amountDigits, note)) {
                                showConfirmSheet = true
                            }
                        },
                        enabled = !isInsufficient && !isSamePocket,
                        loading = uiState.isSubmitting,
                    )
                }
            }
        }
    }

    // Bottom Sheet Pemilih Dompet Asal / Tujuan
    pickerTarget?.let { target ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val blockedId = if (target == TransferPickerTarget.FROM) toPocketId else fromPocketId
        val selectedId = if (target == TransferPickerTarget.FROM) fromPocketId else toPocketId

        ModalBottomSheet(
            onDismissRequest = { pickerTarget = null },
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
                    text = stringResource(
                        if (target == TransferPickerTarget.FROM) {
                            R.string.transfer_select_from_title
                        } else {
                            R.string.transfer_select_to_title
                        },
                    ),
                    style = DompetkuTextStyles.SectionTitle,
                    color = DompetkuColors.TextHeading,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                ) {
                    items(uiState.activePockets, key = { it.id }) { pocket ->
                        val isBlocked = pocket.id == blockedId
                        val isSelected = pocket.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isBlocked) 0.45f else 1f)
                                .clip(DompetkuRadii.CardSmall)
                                .background(
                                    if (isSelected) DompetkuColors.AmberSurfaceSoft else DompetkuColors.Background,
                                )
                                .border(
                                    width = if (isSelected) DompetkuDimens.BorderWidthFocus else DompetkuDimens.BorderWidthThin,
                                    color = if (isSelected) DompetkuColors.Primary else DompetkuColors.Divider,
                                    shape = DompetkuRadii.CardSmall,
                                )
                                .clickable(enabled = !isBlocked, role = Role.RadioButton) {
                                    if (target == TransferPickerTarget.FROM) {
                                        fromPocketId = pocket.id
                                    } else {
                                        toPocketId = pocket.id
                                    }
                                    onClearError()
                                    pickerTarget = null
                                }
                                .padding(DompetkuDimens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PocketAvatar(pocket = pocket, size = 40.dp)
                            Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pocket.name,
                                    style = DompetkuTextStyles.PocketBalance,
                                    color = DompetkuColors.TextHeading,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = RupiahFormat.format(pocket.balance),
                                    style = DompetkuTextStyles.PocketSubtitle,
                                    color = DompetkuColors.TextMuted,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            }
        }
    }

    // Bottom Sheet Konfirmasi Transfer
    if (showConfirmSheet && fromPocket != null && toPocket != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!uiState.isSubmitting) showConfirmSheet = false },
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
                    text = stringResource(R.string.transfer_confirm_title),
                    style = DompetkuTextStyles.PinTitle,
                    color = DompetkuColors.TextHeading,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXxs))
                Text(
                    text = stringResource(R.string.transfer_confirm_subtitle),
                    style = DompetkuTextStyles.PocketSubtitle,
                    color = DompetkuColors.TextMuted,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DompetkuRadii.CardMedium)
                        .background(DompetkuColors.Background)
                        .padding(DompetkuDimens.SpaceMd),
                    verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                ) {
                    ConfirmRow(stringResource(R.string.summary_label_from_pocket), fromPocket.name)
                    ConfirmRow(stringResource(R.string.summary_label_to_pocket), toPocket.name)
                    HorizontalDivider(color = DompetkuColors.Divider)
                    ConfirmRow(stringResource(R.string.summary_label_amount), RupiahFormat.format(parsedAmount))
                    ConfirmRow(
                        "${fromPocket.name} (${stringResource(R.string.summary_label_balance_after)})",
                        RupiahFormat.format(fromPocket.balance - parsedAmount),
                    )
                    ConfirmRow(
                        "${toPocket.name} (${stringResource(R.string.summary_label_balance_after)})",
                        RupiahFormat.format(toPocket.balance + parsedAmount),
                    )
                    if (note.isNotBlank()) {
                        ConfirmRow(stringResource(R.string.summary_label_note), note.trim())
                    }
                }

                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))

                PrimaryButton(
                    text = stringResource(R.string.transfer_confirm_btn),
                    onClick = {
                        onConfirmTransfer(fromPocketId, toPocketId, amountDigits, note)
                    },
                    loading = uiState.isSubmitting,
                    success = uiState.submitSucceeded,
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                SecondaryPillButton(
                    text = stringResource(R.string.action_cancel),
                    enabled = !uiState.isSubmitting,
                    onClick = { showConfirmSheet = false },
                )
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
            }
        }
    }

    // Bottom Sheet Centang Sukses Transfer
    uiState.savedReceipt?.let { receipt ->
        ActionSuccessSheet(
            title = stringResource(R.string.transfer_success_title),
            subtitle = stringResource(R.string.transfer_success_subtitle),
            details = buildList {
                add(stringResource(R.string.summary_label_amount) to RupiahFormat.format(receipt.amount))
                add(stringResource(R.string.summary_label_from_pocket) to receipt.pocketName)
                if (receipt.toPocketName != null) {
                    add(stringResource(R.string.summary_label_to_pocket) to receipt.toPocketName)
                }
                add(
                    "${receipt.pocketName} (${stringResource(R.string.summary_label_balance_after)})" to
                        RupiahFormat.format(receipt.balanceAfter),
                )
                if (receipt.toPocketName != null && receipt.toBalanceAfter != null) {
                    add(
                        "${receipt.toPocketName} (${stringResource(R.string.summary_label_balance_after)})" to
                            RupiahFormat.format(receipt.toBalanceAfter),
                    )
                }
            },
            primaryButtonText = stringResource(R.string.action_done),
            onPrimaryClick = onSuccessDone,
            secondaryButtonText = stringResource(R.string.transfer_again_btn),
            onSecondaryClick = {
                amountDigits = ""
                note = ""
                onTransferAgain()
            },
            onDismiss = onSuccessDone,
        )
    }
}

@Composable
private fun TransferPocketCard(
    label: String,
    pocket: Pocket?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softCardShadow(shape = DompetkuRadii.CardLarge)
            .clip(DompetkuRadii.CardLarge)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(role = Role.Button, onClick = onClick)
            .padding(
                start = DompetkuDimens.SpaceMd,
                end = 68.dp, // ruang aman agar tidak tertimpa tombol tukar
                top = DompetkuDimens.SpaceMd,
                bottom = DompetkuDimens.SpaceMd,
            ),
    ) {
        Text(
            text = label,
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextSecondary,
        )
        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (pocket != null) {
                PocketAvatar(pocket = pocket, size = 40.dp)
                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pocket.name,
                        style = DompetkuTextStyles.CardHeader,
                        color = DompetkuColors.TextHeading,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = RupiahFormat.format(pocket.balance),
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = DompetkuColors.TextMuted,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.trx_select_pocket_hint),
                    style = DompetkuTextStyles.InputBody,
                    color = DompetkuColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun PreviewBalanceLine(
    name: String,
    afterBalance: String,
    isDecrease: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = name,
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))
        Text(
            text = afterBalance,
            style = DompetkuTextStyles.PocketBalance,
            color = if (isDecrease) DompetkuColors.Expense else DompetkuColors.Income,
        )
    }
}

@Composable
private fun ConfirmRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = DompetkuTextStyles.PocketSubtitle,
            color = DompetkuColors.TextSecondary,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
        Text(
            text = value,
            style = DompetkuTextStyles.PocketBalance,
            color = DompetkuColors.TextPrimary,
        )
    }
}

private fun sampleTransferUiState() = TransactionsUiState(
    isLoading = false,
    activePockets = listOf(
        Pocket(
            id = "main",
            name = "Dompet Utama",
            type = Pocket.TYPE_MAIN,
            balance = 500_000L,
            iconKey = Pocket.ICON_KEY_MAIN,
            primary = true,
        ),
        Pocket(
            id = "gopay1",
            name = "GoPay",
            type = Pocket.TYPE_PROVIDER,
            providerId = "gopay",
            balance = 120_000L,
        ),
    ),
)

@Preview(showBackground = true, widthDp = 320, heightDp = 680)
@Composable
private fun TransferScreenPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        TransferScreen(
            initialFromPocketId = "main",
            uiState = sampleTransferUiState(),
            onBackClick = {},
            onClearError = {},
            onValidateForConfirm = { _, _, _, _ -> true },
            onConfirmTransfer = { _, _, _, _ -> },
            onSuccessDone = {},
            onTransferAgain = {},
            onCreatePocketClick = {},
            onRetryLoad = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun TransferScreenPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        TransferScreen(
            initialFromPocketId = "main",
            uiState = sampleTransferUiState(),
            onBackClick = {},
            onClearError = {},
            onValidateForConfirm = { _, _, _, _ -> true },
            onConfirmTransfer = { _, _, _, _ -> },
            onSuccessDone = {},
            onTransferAgain = {},
            onCreatePocketClick = {},
            onRetryLoad = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun TransferScreenPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        TransferScreen(
            initialFromPocketId = "main",
            uiState = sampleTransferUiState(),
            onBackClick = {},
            onClearError = {},
            onValidateForConfirm = { _, _, _, _ -> true },
            onConfirmTransfer = { _, _, _, _ -> },
            onSuccessDone = {},
            onTransferAgain = {},
            onCreatePocketClick = {},
            onRetryLoad = {},
        )
    }
}

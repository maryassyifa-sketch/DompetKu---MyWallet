package id.dompetku.dompetku.feature.transactions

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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import id.dompetku.dompetku.core.util.DateFormat
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.core.util.RupiahVisualTransformation
import id.dompetku.dompetku.data.Categories
import id.dompetku.dompetku.data.CategoryInfo
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.feature.pockets.StyledTextFieldBox
import kotlin.math.roundToInt

/**
 * Layar Catat Pemasukan & Pengeluaran (`transactions/add/{type}?pocketId={pocketId}`).
 * - Switch Pengeluaran / Pemasukan dengan aksen warna semantik.
 * - Input nominal Rupiah besar terformat real-time + chip cepat (+10rb/+50rb/+100rb/+500rb).
 * - Pemilih dompet + pratinjau saldo setelah transaksi (peringatan merah bila saldo kurang).
 * - Grid kategori ikon vektor custom, pemilih tanggal, catatan maks 100 karakter.
 * - Tombol simpan dengan state loading -> centang + Bottom Sheet centang sukses.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    initialType: String,
    initialPocketId: String?,
    uiState: TransactionsUiState,
    onBackClick: () -> Unit,
    onClearError: () -> Unit,
    onSubmit: (
        type: String,
        amountDigits: String,
        pocketId: String?,
        categoryKey: String?,
        note: String,
        occurredAtMillis: Long,
    ) -> Unit,
    onSuccessDone: () -> Unit,
    onAddAnother: () -> Unit,
    onCreatePocketClick: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val normalizedInitialType = if (initialType == TransactionEntry.TYPE_INCOME) {
        TransactionEntry.TYPE_INCOME
    } else {
        TransactionEntry.TYPE_EXPENSE
    }

    var selectedType by rememberSaveable(initialType) { mutableStateOf(normalizedInitialType) }
    var amountDigits by rememberSaveable { mutableStateOf("") }
    var selectedPocketId by rememberSaveable(initialPocketId) { mutableStateOf(initialPocketId) }
    var selectedCategoryKey by rememberSaveable(normalizedInitialType) {
        mutableStateOf(Categories.byType(normalizedInitialType).first().key)
    }
    var occurredAtMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var note by rememberSaveable { mutableStateOf("") }
    var noteFocused by remember { mutableStateOf(false) }

    var showPocketPickerSheet by remember { mutableStateOf(false) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    // Pilih dompet utama secara otomatis jika belum dipilih
    LaunchedEffect(uiState.activePockets) {
        val currentValid = selectedPocketId != null &&
            uiState.activePockets.any { it.id == selectedPocketId }
        if (!currentValid && uiState.activePockets.isNotEmpty()) {
            selectedPocketId = uiState.activePockets.firstOrNull { it.primary }?.id
                ?: uiState.activePockets.first().id
        }
    }

    // Pastikan kategori sesuai tipe aktif
    LaunchedEffect(selectedType) {
        val validKeys = Categories.byType(selectedType).map { it.key }
        if (selectedCategoryKey !in validKeys) {
            selectedCategoryKey = validKeys.first()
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

    val isIncome = selectedType == TransactionEntry.TYPE_INCOME
    val accentColor by animateColorAsState(
        targetValue = if (isIncome) DompetkuColors.Income else DompetkuColors.Expense,
        animationSpec = tween(if (reduceMotion) 0 else 200),
        label = "trx_type_accent",
    )

    val selectedPocket = remember(selectedPocketId, uiState.activePockets) {
        uiState.activePockets.firstOrNull { it.id == selectedPocketId }
    }
    val parsedAmount = RupiahFormat.parseToLong(amountDigits)
    val previewBalanceAfter = selectedPocket?.let { pocket ->
        if (isIncome) pocket.balance + parsedAmount else pocket.balance - parsedAmount
    }
    val isPreviewInsufficient = !isIncome && selectedPocket != null && parsedAmount > selectedPocket.balance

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
                text = stringResource(
                    if (isIncome) R.string.trx_add_title_income else R.string.trx_add_title_expense,
                ),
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

            uiState.activePockets.isEmpty() -> {
                Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                    EmptyState(
                        title = stringResource(R.string.trx_no_pockets_title),
                        subtitle = stringResource(R.string.trx_no_pockets_subtitle),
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
                    // 1. Segmented Switch Pengeluaran / Pemasukan
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DompetkuRadii.Pill)
                            .background(DompetkuColors.SurfaceInput)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TypeSwitchSegment(
                            label = stringResource(R.string.trx_type_expense),
                            selected = !isIncome,
                            activeColor = DompetkuColors.Expense,
                            activeBg = DompetkuColors.Surface,
                            onClick = {
                                selectedType = TransactionEntry.TYPE_EXPENSE
                                onClearError()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TypeSwitchSegment(
                            label = stringResource(R.string.trx_type_income),
                            selected = isIncome,
                            activeColor = DompetkuColors.Income,
                            activeBg = DompetkuColors.Surface,
                            onClick = {
                                selectedType = TransactionEntry.TYPE_INCOME
                                onClearError()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // 2. Hero Input Nominal Rupiah + Chip Cepat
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
                                color = accentColor,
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
                                    color = accentColor,
                                    fontFeatureSettings = "tnum",
                                ),
                                cursorBrush = SolidColor(accentColor),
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

                        // Chip nominal cepat
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                        ) {
                            listOf(
                                R.string.trx_chip_10k to 10_000L,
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

                    // 3. Pemilih Dompet + Pratinjau Saldo Akhir
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .softCardShadow(shape = DompetkuRadii.CardLarge)
                            .clip(DompetkuRadii.CardLarge)
                            .background(DompetkuColors.Surface)
                            .pressScaleClickable(
                                role = Role.Button,
                                enabled = !uiState.isSubmitting,
                                onClick = { showPocketPickerSheet = true },
                            )
                            .padding(DompetkuDimens.SpaceMd),
                    ) {
                        Text(
                            text = stringResource(
                                if (isIncome) R.string.trx_pocket_label_income else R.string.trx_pocket_label_expense,
                            ),
                            style = DompetkuTextStyles.PocketSubtitle,
                            color = DompetkuColors.TextMuted,
                        )
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selectedPocket != null) {
                                PocketAvatar(pocket = selectedPocket, size = 40.dp)
                                Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedPocket.name,
                                        style = DompetkuTextStyles.CardHeader,
                                        color = DompetkuColors.TextHeading,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = RupiahFormat.format(selectedPocket.balance),
                                        style = DompetkuTextStyles.PocketSubtitle,
                                        color = DompetkuColors.TextMuted,
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.trx_select_pocket_hint),
                                    style = DompetkuTextStyles.InputBody,
                                    color = DompetkuColors.TextSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Text(
                                text = "›",
                                style = DompetkuTextStyles.PinTitle,
                                color = DompetkuColors.TextSecondary,
                            )
                        }

                        if (selectedPocket != null && parsedAmount > 0L && previewBalanceAfter != null) {
                            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(DompetkuRadii.SearchField)
                                    .background(
                                        if (isPreviewInsufficient) {
                                            DompetkuColors.ExpenseContainer
                                        } else {
                                            DompetkuColors.Background
                                        },
                                    )
                                    .padding(horizontal = DompetkuDimens.SpaceSm, vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (isPreviewInsufficient) {
                                        stringResource(
                                            R.string.trx_error_insufficient_balance,
                                            selectedPocket.name,
                                            RupiahFormat.format(selectedPocket.balance),
                                        )
                                    } else {
                                        stringResource(
                                            R.string.trx_balance_after_preview,
                                            RupiahFormat.format(previewBalanceAfter),
                                        )
                                    },
                                    style = DompetkuTextStyles.PocketSubtitle.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (isPreviewInsufficient) {
                                        DompetkuColors.Expense
                                    } else {
                                        DompetkuColors.TextPrimary
                                    },
                                )
                            }
                        }
                    }

                    // 4. Grid Kategori (4 kolom responsif)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .softCardShadow(shape = DompetkuRadii.CardLarge)
                            .clip(DompetkuRadii.CardLarge)
                            .background(DompetkuColors.Surface)
                            .padding(DompetkuDimens.SpaceMd),
                    ) {
                        Text(
                            text = stringResource(R.string.trx_category_label),
                            style = DompetkuTextStyles.CardHeader,
                            color = DompetkuColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))
                        AnimatedContent(
                            targetState = selectedType,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                                }
                            },
                            label = "category_grid_switch",
                        ) { typeKey ->
                            val categories = Categories.byType(typeKey)
                            Column(verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs)) {
                                categories.chunked(4).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                                    ) {
                                        rowItems.forEach { cat ->
                                            CategoryTileChip(
                                                category = cat,
                                                selected = selectedCategoryKey == cat.key,
                                                onClick = { selectedCategoryKey = cat.key },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(4 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Tanggal & Catatan
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .softCardShadow(shape = DompetkuRadii.CardLarge)
                            .clip(DompetkuRadii.CardLarge)
                            .background(DompetkuColors.Surface)
                            .padding(DompetkuDimens.SpaceMd),
                        verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceMd),
                    ) {
                        // Pemilih Tanggal
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DompetkuRadii.InputField)
                                .background(DompetkuColors.SurfaceInput)
                                .pressScaleClickable(
                                    role = Role.Button,
                                    enabled = !uiState.isSubmitting,
                                    onClick = { showDatePickerDialog = true },
                                )
                                .padding(horizontal = DompetkuDimens.SpaceMd, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_calendar),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.trx_date_label),
                                    style = DompetkuTextStyles.BadgeMicro,
                                    color = DompetkuColors.TextSecondary,
                                )
                                Text(
                                    text = DateFormat.formatFullDate(occurredAtMillis),
                                    style = DompetkuTextStyles.InputBody.copy(fontWeight = FontWeight.SemiBold),
                                    color = DompetkuColors.TextPrimary,
                                )
                            }
                        }

                        // Catatan opsional (maks 100 karakter)
                        Column {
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
                    }

                    // Error Banner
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
                            if (isIncome) R.string.trx_save_income_btn else R.string.trx_save_expense_btn,
                        ),
                        onClick = {
                            onSubmit(
                                selectedType,
                                amountDigits,
                                selectedPocketId,
                                selectedCategoryKey,
                                note,
                                occurredAtMillis,
                            )
                        },
                        enabled = !isPreviewInsufficient,
                        loading = uiState.isSubmitting,
                        success = uiState.submitSucceeded,
                    )
                }
            }
        }
    }

    // Modal Bottom Sheet Pemilih Dompet
    if (showPocketPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPocketPickerSheet = false },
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
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
                ) {
                    items(uiState.activePockets, key = { it.id }) { pocket ->
                        val isSelected = pocket.id == selectedPocketId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DompetkuRadii.CardSmall)
                                .background(
                                    if (isSelected) DompetkuColors.AmberSurfaceSoft else DompetkuColors.Background,
                                )
                                .border(
                                    width = if (isSelected) DompetkuDimens.BorderWidthFocus else DompetkuDimens.BorderWidthThin,
                                    color = if (isSelected) DompetkuColors.Primary else DompetkuColors.Divider,
                                    shape = DompetkuRadii.CardSmall,
                                )
                                .clickable(role = Role.RadioButton) {
                                    selectedPocketId = pocket.id
                                    onClearError()
                                    showPocketPickerSheet = false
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

    // Material3 DatePickerDialog
    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = occurredAtMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedDate ->
                            occurredAtMillis = pickedDate
                        }
                        showDatePickerDialog = false
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_done),
                        style = DompetkuTextStyles.ActionLink,
                        color = DompetkuColors.TextPrimary,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = DompetkuTextStyles.ActionLink,
                        color = DompetkuColors.TextMuted,
                    )
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Bottom Sheet Centang Sukses
    uiState.savedReceipt?.let { receipt ->
        val catLabel = Categories.findByKey(receipt.categoryKey)?.let { stringResource(it.labelRes) }
        ActionSuccessSheet(
            title = stringResource(
                if (receipt.type == TransactionEntry.TYPE_INCOME) {
                    R.string.trx_success_income_title
                } else {
                    R.string.trx_success_expense_title
                },
            ),
            subtitle = stringResource(R.string.trx_success_subtitle),
            details = buildList {
                add(
                    stringResource(R.string.summary_label_amount) to RupiahFormat.formatSigned(
                        receipt.amount,
                        isPositive = receipt.type == TransactionEntry.TYPE_INCOME,
                    ),
                )
                add(stringResource(R.string.summary_label_pocket) to receipt.pocketName)
                add(stringResource(R.string.summary_label_balance_after) to RupiahFormat.format(receipt.balanceAfter))
                if (catLabel != null) {
                    add(stringResource(R.string.summary_label_category) to catLabel)
                }
                if (!receipt.note.isNullOrBlank()) {
                    add(stringResource(R.string.summary_label_note) to receipt.note)
                }
            },
            primaryButtonText = stringResource(R.string.action_done),
            onPrimaryClick = onSuccessDone,
            secondaryButtonText = stringResource(R.string.trx_add_again_btn),
            onSecondaryClick = {
                amountDigits = ""
                note = ""
                onAddAnother()
            },
            onDismiss = onSuccessDone,
        )
    }
}

@Composable
private fun TypeSwitchSegment(
    label: String,
    selected: Boolean,
    activeColor: Color,
    activeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val bg by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        animationSpec = tween(if (reduceMotion) 0 else 180),
        label = "type_seg_bg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) activeColor else DompetkuColors.TextMuted,
        animationSpec = tween(if (reduceMotion) 0 else 180),
        label = "type_seg_text",
    )
    Box(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(DompetkuRadii.Pill)
            .background(bg)
            .pressScaleClickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = DompetkuTextStyles.PillLabel,
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun CategoryTileChip(
    category: CategoryInfo,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(DompetkuRadii.CardSmall)
            .background(if (selected) DompetkuColors.AmberSurfaceSoft else DompetkuColors.Background)
            .border(
                width = if (selected) DompetkuDimens.BorderWidthFocus else DompetkuDimens.BorderWidthThin,
                color = if (selected) DompetkuColors.Primary else DompetkuColors.Divider,
                shape = DompetkuRadii.CardSmall,
            )
            .pressScaleClickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = category.iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(category.labelRes),
            style = DompetkuTextStyles.TileLabel.copy(fontSize = 10.sp),
            color = DompetkuColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private fun sampleTrxUiState() = TransactionsUiState(
    isLoading = false,
    activePockets = listOf(
        Pocket(
            id = "main",
            name = "Dompet Utama",
            type = Pocket.TYPE_MAIN,
            balance = 250_000L,
            iconKey = Pocket.ICON_KEY_MAIN,
            primary = true,
        ),
    ),
)

@Preview(showBackground = true, widthDp = 320, heightDp = 680)
@Composable
private fun AddTransactionPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        AddTransactionScreen(
            initialType = TransactionEntry.TYPE_EXPENSE,
            initialPocketId = "main",
            uiState = sampleTrxUiState(),
            onBackClick = {},
            onClearError = {},
            onSubmit = { _, _, _, _, _, _ -> },
            onSuccessDone = {},
            onAddAnother = {},
            onCreatePocketClick = {},
            onRetryLoad = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AddTransactionPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        AddTransactionScreen(
            initialType = TransactionEntry.TYPE_INCOME,
            initialPocketId = "main",
            uiState = sampleTrxUiState(),
            onBackClick = {},
            onClearError = {},
            onSubmit = { _, _, _, _, _, _ -> },
            onSuccessDone = {},
            onAddAnother = {},
            onCreatePocketClick = {},
            onRetryLoad = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun AddTransactionPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        AddTransactionScreen(
            initialType = TransactionEntry.TYPE_EXPENSE,
            initialPocketId = "main",
            uiState = sampleTrxUiState(),
            onBackClick = {},
            onClearError = {},
            onSubmit = { _, _, _, _, _, _ -> },
            onSuccessDone = {},
            onAddAnother = {},
            onCreatePocketClick = {},
            onRetryLoad = {},
        )
    }
}

package id.dompetku.dompetku.feature.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import id.dompetku.dompetku.core.theme.StaggeredEntrance
import id.dompetku.dompetku.core.theme.dompetkuAmbientBackground
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.theme.subtleDotPattern
import id.dompetku.dompetku.core.ui.ActionSuccessSheet
import id.dompetku.dompetku.core.ui.EmptyState
import id.dompetku.dompetku.core.ui.ErrorBanner
import id.dompetku.dompetku.core.ui.ErrorStateCard
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.PocketAvatar
import id.dompetku.dompetku.core.ui.PrimaryButton
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.data.model.CardItem
import id.dompetku.dompetku.data.model.Pocket
import kotlin.math.roundToInt

/**
 * Layar Tambah Kartu (`cards/add`) dengan pratinjau langsung [VirtualCard] yang berubah real-time
 * saat nama, label 4 digit, atau tema (`cream` / `yellow` / `dark`) dipilih (USULAN_UI.md §2.7).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCardScreen(
    uiState: CardsUiState,
    onBackClick: () -> Unit,
    onClearError: () -> Unit,
    onCreateCard: (holderName: String, pocketId: String?, last4: String?, theme: String) -> Unit,
    onSuccessDismissed: () -> Unit,
    onCreatePocketClick: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var holderName by rememberSaveable {
        mutableStateOf(uiState.defaultHolderName.take(CardItem.MAX_HOLDER_NAME_LENGTH))
    }
    var hasAutoFilledName by rememberSaveable { mutableStateOf(uiState.defaultHolderName.isNotBlank()) }
    var selectedPocketId by rememberSaveable { mutableStateOf(uiState.primaryPocket?.id) }
    var last4Digits by rememberSaveable { mutableStateOf("") }
    var selectedTheme by rememberSaveable { mutableStateOf(CardItem.THEME_CREAM) }
    var showPocketPickerSheet by remember { mutableStateOf(false) }

    val reduceMotion = LocalReduceMotion.current
    val shakeOffsetX = remember { Animatable(0f) }
    val previewBounce = remember { Animatable(1f) }

    // Isi otomatis nama pemilik dari profil pengguna saat stream siap jika belum diisi pengguna
    LaunchedEffect(uiState.defaultHolderName) {
        if (!hasAutoFilledName && uiState.defaultHolderName.isNotBlank() && holderName.isBlank()) {
            holderName = uiState.defaultHolderName.take(CardItem.MAX_HOLDER_NAME_LENGTH)
            hasAutoFilledName = true
        }
    }

    // Pilih otomatis Dompet Utama jika belum ada dompet terpilih
    LaunchedEffect(uiState.activePockets) {
        if (selectedPocketId == null || uiState.activePockets.none { it.id == selectedPocketId }) {
            selectedPocketId = uiState.primaryPocket?.id
        }
    }

    // Animasi getar lembut bila validasi gagal
    LaunchedEffect(uiState.formShakeTrigger) {
        if (uiState.formShakeTrigger > 0 && !reduceMotion) {
            listOf(-16f, 16f, -12f, 12f, -6f, 0f).forEach { target ->
                shakeOffsetX.animateTo(target, tween(durationMillis = 48))
            }
        }
    }

    // Animasi pantulan halus pada pratinjau saat tema diganti
    LaunchedEffect(selectedTheme) {
        if (!reduceMotion) {
            previewBounce.snapTo(0.95f)
            previewBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val selectedPocket = uiState.activePockets.firstOrNull { it.id == selectedPocketId }
    val isLast4Partial = last4Digits.isNotEmpty() && last4Digits.length < CardItem.LAST4_LENGTH

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .dompetkuAmbientBackground()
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
                    .pressScaleClickable(
                        pressedScale = 0.9f,
                        role = Role.Button,
                        onClick = onBackClick,
                    ),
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
                text = stringResource(R.string.cards_add_title),
                style = DompetkuTextStyles.SectionTitle,
                color = DompetkuColors.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        when {
            uiState.isLoading && uiState.activePockets.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DompetkuDimens.ScreenPaddingH),
                ) {
                    LoadingStateSkeleton()
                }
            }

            uiState.loadErrorRes != null && uiState.activePockets.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DompetkuDimens.ScreenPaddingH),
                ) {
                    ErrorStateCard(
                        message = stringResource(uiState.loadErrorRes),
                        onRetry = onRetryLoad,
                    )
                }
            }

            uiState.activePockets.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DompetkuDimens.ScreenPaddingH),
                ) {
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
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (uiState.loadErrorRes != null) {
                        ErrorBanner(
                            message = stringResource(uiState.loadErrorRes),
                            actionLabel = stringResource(R.string.action_retry),
                            onActionClick = onRetryLoad,
                            modifier = Modifier.padding(bottom = DompetkuDimens.SpaceSm),
                        )
                    }

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))

                    // 1. Pratinjau Langsung VirtualCard (real-time + miring 3D + pantulan ganti tema)
                    StaggeredEntrance(index = 0) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            VirtualCard(
                                holderName = holderName.trim().ifEmpty {
                                    uiState.defaultHolderName.ifBlank { stringResource(R.string.auth_default_user_name) }
                                },
                                theme = selectedTheme,
                                last4 = last4Digits.takeIf { it.isNotEmpty() },
                                animateEntrance = true,
                                interactiveTilt = true,
                                tiltMode = CardTiltMode.HORIZONTAL_ONLY,
                                modifier = Modifier
                                    .width(152.dp)
                                    .graphicsLayer {
                                        scaleX = previewBounce.value
                                        scaleY = previewBounce.value
                                    },
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.cards_add_preview_hint),
                                style = DompetkuTextStyles.PocketSubtitle.copy(fontSize = 11.5.sp),
                                color = DompetkuColors.TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

                    // 2. Pemilih Tema Kartu (Krem / Kuning / Gelap)
                    StaggeredEntrance(index = 1) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .softCardShadow(shape = DompetkuRadii.CardLarge)
                                .clip(DompetkuRadii.CardLarge)
                                .background(DompetkuColors.Surface)
                                .subtleDotPattern(columns = 5, rows = 3, alignEnd = true)
                                .padding(DompetkuDimens.SpaceMd),
                        ) {
                            Text(
                                text = stringResource(R.string.cards_add_theme_label),
                                style = DompetkuTextStyles.PocketBalance,
                                color = DompetkuColors.TextHeading,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CardThemeSwatchItem(
                                    label = stringResource(R.string.cards_theme_cream),
                                    gradient = Brush.linearGradient(
                                        listOf(DompetkuColors.CardCreamStart, DompetkuColors.CardCreamEnd),
                                    ),
                                    checkTint = DompetkuColors.TextHeading,
                                    selected = selectedTheme == CardItem.THEME_CREAM,
                                    onClick = { selectedTheme = CardItem.THEME_CREAM },
                                    modifier = Modifier.weight(1f),
                                )
                                CardThemeSwatchItem(
                                    label = stringResource(R.string.cards_theme_yellow),
                                    gradient = Brush.linearGradient(
                                        listOf(DompetkuColors.CardYellowStart, DompetkuColors.CardYellowEnd),
                                    ),
                                    checkTint = DompetkuColors.OnPrimaryDark,
                                    selected = selectedTheme == CardItem.THEME_YELLOW,
                                    onClick = { selectedTheme = CardItem.THEME_YELLOW },
                                    modifier = Modifier.weight(1f),
                                )
                                CardThemeSwatchItem(
                                    label = stringResource(R.string.cards_theme_dark),
                                    gradient = Brush.linearGradient(
                                        listOf(DompetkuColors.CardDark, DompetkuColors.CardDarkEnd),
                                    ),
                                    checkTint = DompetkuColors.Primary,
                                    selected = selectedTheme == CardItem.THEME_DARK,
                                    onClick = { selectedTheme = CardItem.THEME_DARK },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))

                    // 3. Form Detail Kartu
                    StaggeredEntrance(index = 2) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(shakeOffsetX.value.roundToInt(), 0) }
                                .softCardShadow(shape = DompetkuRadii.CardLarge)
                                .clip(DompetkuRadii.CardLarge)
                                .background(DompetkuColors.Surface)
                                .padding(DompetkuDimens.SpaceMd),
                            verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceMd),
                        ) {
                            // Input Nama di Kartu
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.cards_add_holder_label),
                                        style = DompetkuTextStyles.PocketBalance,
                                        color = DompetkuColors.TextHeading,
                                    )
                                    Text(
                                        text = stringResource(R.string.cards_add_holder_counter, holderName.length),
                                        style = DompetkuTextStyles.PocketSubtitle,
                                        color = DompetkuColors.TextSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = DompetkuDimens.InputHeight)
                                        .clip(DompetkuRadii.InputField)
                                        .background(DompetkuColors.SurfaceInput)
                                        .padding(horizontal = DompetkuDimens.SpaceMd, vertical = 14.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    BasicTextField(
                                        value = holderName,
                                        onValueChange = { input ->
                                            holderName = input.take(CardItem.MAX_HOLDER_NAME_LENGTH)
                                            onClearError()
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                        ),
                                        textStyle = DompetkuTextStyles.InputBody.copy(
                                            color = DompetkuColors.TextHeading,
                                        ),
                                        cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                                        modifier = Modifier.fillMaxWidth(),
                                        decorationBox = { inner ->
                                            if (holderName.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.cards_add_holder_hint),
                                                    style = DompetkuTextStyles.InputBody,
                                                    color = DompetkuColors.TextSecondary,
                                                )
                                            }
                                            inner()
                                        },
                                    )
                                }
                            }

                            // Pemilih Dompet Terhubung
                            Column {
                                Text(
                                    text = stringResource(R.string.cards_add_pocket_label),
                                    style = DompetkuTextStyles.PocketBalance,
                                    color = DompetkuColors.TextHeading,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clip(DompetkuRadii.InputField)
                                        .background(DompetkuColors.SurfaceInput)
                                        .pressScaleClickable(
                                            pressedScale = 0.98f,
                                            role = Role.Button,
                                            onClick = { showPocketPickerSheet = true },
                                        )
                                        .padding(horizontal = DompetkuDimens.SpaceMd, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (selectedPocket != null) {
                                        PocketAvatar(pocket = selectedPocket, size = 32.dp)
                                        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = selectedPocket.name,
                                                style = DompetkuTextStyles.PocketBalance,
                                                color = DompetkuColors.TextHeading,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = RupiahFormat.format(selectedPocket.balance),
                                                style = DompetkuTextStyles.PocketSubtitle,
                                                color = DompetkuColors.TextMuted,
                                                maxLines = 1,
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
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_chevron_down),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            // Input 4 Digit Label (Opsional)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.cards_add_last4_label),
                                        style = DompetkuTextStyles.PocketBalance,
                                        color = DompetkuColors.TextHeading,
                                    )
                                    Text(
                                        text = stringResource(R.string.cards_add_last4_counter, last4Digits.length),
                                        style = DompetkuTextStyles.PocketSubtitle,
                                        color = if (isLast4Partial) DompetkuColors.Expense else DompetkuColors.TextSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = DompetkuDimens.InputHeight)
                                        .clip(DompetkuRadii.InputField)
                                        .background(DompetkuColors.SurfaceInput)
                                        .border(
                                            width = if (isLast4Partial) 1.5.dp else 0.dp,
                                            color = if (isLast4Partial) DompetkuColors.Expense else Color.Transparent,
                                            shape = DompetkuRadii.InputField,
                                        )
                                        .padding(horizontal = DompetkuDimens.SpaceMd, vertical = 14.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    BasicTextField(
                                        value = last4Digits,
                                        onValueChange = { input ->
                                            val digits = input.filter { it in '0'..'9' }.take(CardItem.LAST4_LENGTH)
                                            last4Digits = digits
                                            onClearError()
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = DompetkuTextStyles.InputBody.copy(
                                            color = DompetkuColors.TextHeading,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                                        modifier = Modifier.fillMaxWidth(),
                                        decorationBox = { inner ->
                                            if (last4Digits.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.cards_add_last4_hint),
                                                    style = DompetkuTextStyles.InputBody,
                                                    color = DompetkuColors.TextSecondary,
                                                )
                                            }
                                            inner()
                                        },
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.cards_add_last4_helper),
                                    style = DompetkuTextStyles.PocketSubtitle,
                                    color = DompetkuColors.TextSecondary,
                                )
                            }

                            uiState.formErrorRes?.let { errorRes ->
                                ErrorBanner(message = stringResource(errorRes))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
                }

                // Sticky Bottom CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DompetkuColors.Background)
                        .padding(
                            horizontal = DompetkuDimens.ScreenPaddingH,
                            vertical = DompetkuDimens.SpaceSm,
                        ),
                ) {
                    PrimaryButton(
                        text = stringResource(R.string.cards_add_submit_btn),
                        enabled = !uiState.isSubmitting,
                        loading = uiState.isSubmitting,
                        success = uiState.submitSucceeded,
                        onClick = {
                            onCreateCard(
                                holderName,
                                selectedPocketId,
                                last4Digits.takeIf { it.isNotBlank() },
                                selectedTheme,
                            )
                        },
                    )
                }
            }
        }
    }

    // Bottom Sheet Pilih Dompet Terhubung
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
                    modifier = Modifier.heightIn(max = 320.dp),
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
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) DompetkuColors.Primary else Color.Transparent,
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
                            PocketAvatar(pocket = pocket, size = 36.dp)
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
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(DompetkuDimens.SpaceLg))
            }
        }
    }

    // Bottom Sheet Centang Sukses
    uiState.createdCard?.let { created ->
        val linked = uiState.pocketFor(created) ?: selectedPocket
        val themeLabel = when (created.theme) {
            CardItem.THEME_YELLOW -> stringResource(R.string.cards_theme_yellow)
            CardItem.THEME_DARK -> stringResource(R.string.cards_theme_dark)
            else -> stringResource(R.string.cards_theme_cream)
        }
        ActionSuccessSheet(
            title = stringResource(R.string.cards_add_success_title),
            subtitle = stringResource(R.string.cards_add_success_subtitle),
            details = buildList {
                add(stringResource(R.string.cards_detail_holder_label) to created.holderName)
                add(stringResource(R.string.cards_detail_theme_label) to themeLabel)
                if (linked != null) {
                    add(stringResource(R.string.cards_detail_pocket_label) to linked.name)
                }
                if (!created.last4.isNullOrBlank()) {
                    add(
                        stringResource(R.string.cards_detail_last4_label) to
                            stringResource(R.string.trx_card_masked_last4, created.last4),
                    )
                }
            },
            primaryButtonText = stringResource(R.string.action_done),
            onPrimaryClick = onSuccessDismissed,
            onDismiss = onSuccessDismissed,
        )
    }
}

@Composable
private fun CardThemeSwatchItem(
    label: String,
    gradient: Brush,
    checkTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(DompetkuRadii.CardSmall)
            .background(if (selected) DompetkuColors.AmberSurfaceSoft else DompetkuColors.Background)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) DompetkuColors.TextHeading else DompetkuColors.Divider,
                shape = DompetkuRadii.CardSmall,
            )
            .pressScaleClickable(
                pressedScale = 0.94f,
                role = Role.RadioButton,
                hapticFeedback = true,
                onClick = onClick,
            )
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(gradient)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) DompetkuColors.TextHeading else DompetkuColors.BorderSubtle,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Text(
                    text = "✓",
                    style = DompetkuTextStyles.PillLabel.copy(fontSize = 14.sp),
                    color = checkTint,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = DompetkuTextStyles.PocketSubtitle.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = DompetkuColors.TextPrimary,
            maxLines = 1,
        )
    }
}

private fun sampleAddCardState(): CardsUiState {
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
    )
}

@Preview(showBackground = true, widthDp = 320, heightDp = 720)
@Composable
private fun AddCardScreenPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        AddCardScreen(
            uiState = sampleAddCardState(),
            onBackClick = {},
            onClearError = {},
            onCreateCard = { _, _, _, _ -> },
            onSuccessDismissed = {},
            onCreatePocketClick = {},
            onRetryLoad = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AddCardScreenPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        AddCardScreen(
            uiState = sampleAddCardState(),
            onBackClick = {},
            onClearError = {},
            onCreateCard = { _, _, _, _ -> },
            onSuccessDismissed = {},
            onCreatePocketClick = {},
            onRetryLoad = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun AddCardScreenPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        AddCardScreen(
            uiState = sampleAddCardState(),
            onBackClick = {},
            onClearError = {},
            onCreateCard = { _, _, _, _ -> },
            onSuccessDismissed = {},
            onCreatePocketClick = {},
            onRetryLoad = {},
        )
    }
}

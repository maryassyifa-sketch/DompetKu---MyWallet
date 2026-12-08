package id.dompetku.dompetku.feature.pockets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import id.dompetku.dompetku.core.ui.PrimaryButton
import id.dompetku.dompetku.core.ui.ProviderInitialBadge
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.core.util.RupiahVisualTransformation
import id.dompetku.dompetku.data.ProvidersCatalog
import id.dompetku.dompetku.data.model.ProviderInfo
import kotlin.math.roundToInt

private enum class ProviderKindFilter {
    ALL,
    EWALLET,
    BANK,
}

/**
 * Layar Katalog Hubungkan Provider (`pockets/link`):
 * Menampilkan GoPay, DANA, OVO, ShopeePay, LinkAja, Bank Jago, BCA, BRI, BNI, Mandiri, BSI, SeaBank, blu
 * dengan logo buatan sendiri (lingkaran berwarna + inisial tebal).
 */
@Composable
fun LinkProviderScreen(
    uiState: PocketsUiState,
    onBackClick: () -> Unit,
    onSelectProvider: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedKind by rememberSaveable { mutableStateOf(ProviderKindFilter.ALL) }

    val filteredProviders = remember(searchQuery, selectedKind) {
        val kindValue = when (selectedKind) {
            ProviderKindFilter.ALL -> null
            ProviderKindFilter.EWALLET -> ProviderInfo.KIND_EWALLET
            ProviderKindFilter.BANK -> ProviderInfo.KIND_BANK
        }
        val q = searchQuery.trim().lowercase()
        ProvidersCatalog.byKind(kindValue).filter { provider ->
            q.isEmpty() || provider.name.lowercase().contains(q) || provider.id.contains(q)
        }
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
                text = stringResource(R.string.link_provider_title),
                style = DompetkuTextStyles.SectionTitle,
                color = DompetkuColors.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Kolom Cari Provider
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
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = DompetkuTextStyles.InputBody.copy(color = DompetkuColors.TextPrimary),
                cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.link_provider_search_hint),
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
            if (searchQuery.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { searchQuery = "" },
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

        // Filter E-Wallet / Bank
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DompetkuDimens.ScreenPaddingH),
            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceXs),
        ) {
            listOf(
                ProviderKindFilter.ALL to R.string.link_provider_filter_all,
                ProviderKindFilter.EWALLET to R.string.link_provider_filter_ewallet,
                ProviderKindFilter.BANK to R.string.link_provider_filter_bank,
            ).forEach { (filter, labelRes) ->
                val selected = selectedKind == filter
                val reduceMotion = LocalReduceMotion.current
                val bg by animateColorAsState(
                    targetValue = if (selected) DompetkuColors.SurfaceInput else Color.Transparent,
                    animationSpec = tween(if (reduceMotion) 0 else 160),
                    label = "prov_filter_bg_${filter.name}",
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = DompetkuDimens.FilterChipHeight)
                        .clip(DompetkuRadii.Pill)
                        .background(bg)
                        .pressScaleClickable(role = Role.Tab, onClick = { selectedKind = filter })
                        .padding(horizontal = DompetkuDimens.SpaceMd, vertical = 7.dp),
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

            uiState.errorMessageRes != null && uiState.activePockets.isEmpty() -> {
                Box(modifier = Modifier.padding(horizontal = DompetkuDimens.ScreenPaddingH)) {
                    ErrorStateCard(
                        message = stringResource(uiState.errorMessageRes),
                        onRetry = onRetry,
                    )
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = DompetkuDimens.ScreenPaddingH,
                        end = DompetkuDimens.ScreenPaddingH,
                        top = 2.dp,
                        bottom = DompetkuDimens.SpaceXl,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceSm),
                    verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceSm),
                ) {
                    item(
                        key = "manual_mode_banner",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DompetkuRadii.CardSmall)
                                .background(DompetkuColors.AmberSurfaceSoft)
                                .padding(DompetkuDimens.SpaceSm),
                        ) {
                            Text(
                                text = stringResource(R.string.link_provider_manual_banner),
                                style = DompetkuTextStyles.PocketSubtitle,
                                color = DompetkuColors.OnPrimaryDark,
                            )
                        }
                    }

                    if (filteredProviders.isEmpty()) {
                        item(
                            key = "empty_provider_search",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            EmptyState(
                                title = stringResource(R.string.link_provider_empty_title),
                                subtitle = stringResource(R.string.link_provider_empty_subtitle),
                            )
                        }
                    } else {
                        items(
                            items = filteredProviders,
                            key = { it.id },
                        ) { provider ->
                            val isConnected = provider.id in uiState.connectedProviderIds
                            ProviderCatalogCard(
                                provider = provider,
                                isConnected = isConnected,
                                onClick = { onSelectProvider(provider.id) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderCatalogCard(
    provider: ProviderInfo,
    isConnected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 136.dp)
            .softCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(role = Role.Button, onClick = onClick)
            .padding(DompetkuDimens.SpaceMd),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            ProviderInitialBadge(provider = provider, size = 48.dp)
            if (isConnected) {
                Box(
                    modifier = Modifier
                        .clip(DompetkuRadii.Pill)
                        .background(DompetkuColors.IncomeContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = stringResource(R.string.link_provider_connected_badge),
                        style = DompetkuTextStyles.BadgeMicro,
                        color = DompetkuColors.Income,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceSm))

        Column {
            Text(
                text = provider.name,
                style = DompetkuTextStyles.CardHeader,
                color = DompetkuColors.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    if (provider.isEwallet) {
                        R.string.link_provider_filter_ewallet
                    } else {
                        R.string.link_provider_filter_bank
                    },
                ),
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextSecondary,
                maxLines = 1,
            )
        }
    }
}

/**
 * Halaman form hubungkan provider tertentu dalam mode manual (`pockets/link/{providerId}`).
 */
@Composable
fun LinkProviderFormScreen(
    uiState: PocketsUiState,
    providerId: String,
    onBackClick: () -> Unit,
    onSubmitLink: (
        provider: ProviderInfo,
        accountName: String,
        maskedLabel: String,
        balanceDigits: String,
        successTitle: String,
        successSubtitle: String,
    ) -> Unit,
    onSuccessDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val provider = remember(providerId) { ProvidersCatalog.findById(providerId) }

    var accountName by rememberSaveable(providerId) { mutableStateOf(provider?.name.orEmpty()) }
    var maskedLabel by rememberSaveable(providerId) { mutableStateOf("") }
    var balanceDigits by rememberSaveable(providerId) { mutableStateOf("") }
    var nameFocused by remember { mutableStateOf(false) }
    var maskedFocused by remember { mutableStateOf(false) }
    var balanceFocused by remember { mutableStateOf(false) }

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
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
                text = if (provider != null) {
                    stringResource(R.string.link_provider_form_title, provider.name)
                } else {
                    stringResource(R.string.link_provider_title)
                },
                style = DompetkuTextStyles.SectionTitle,
                color = DompetkuColors.TextHeading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (provider == null) {
            Box(modifier = Modifier.padding(DompetkuDimens.ScreenPaddingH)) {
                EmptyState(
                    title = stringResource(R.string.link_provider_empty_title),
                    subtitle = stringResource(R.string.link_provider_empty_subtitle),
                    actionLabel = stringResource(R.string.cd_back),
                    onActionClick = onBackClick,
                )
            }
        } else {
            val successTitle = stringResource(R.string.link_provider_success_title, provider.name)
            val successSubtitle = stringResource(R.string.link_provider_success_subtitle)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = DompetkuDimens.ScreenPaddingH),
                verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceMd),
            ) {
                // Hero Provider Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .softCardShadow(shape = DompetkuRadii.CardLarge)
                        .clip(DompetkuRadii.CardLarge)
                        .background(DompetkuColors.Surface)
                        .padding(DompetkuDimens.SpaceMd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProviderInitialBadge(provider = provider, size = 56.dp)
                    Spacer(modifier = Modifier.width(DompetkuDimens.SpaceMd))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = provider.name,
                            style = DompetkuTextStyles.SectionTitle,
                            color = DompetkuColors.TextHeading,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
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
                    }
                }

                // Form Nama Akun, Nomor Tersamar, Saldo Awal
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
                    Column {
                        Text(
                            text = stringResource(R.string.link_provider_account_name_label),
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
                                value = accountName,
                                onValueChange = { accountName = it.take(PocketsViewModel.MAX_POCKET_NAME_LENGTH) },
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
                                        if (accountName.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.link_provider_account_name_hint, provider.name),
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

                    Column {
                        Text(
                            text = stringResource(R.string.link_provider_masked_label),
                            style = DompetkuTextStyles.PocketBalance,
                            color = DompetkuColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXs))
                        StyledTextFieldBox(focused = maskedFocused, isError = false) {
                            BasicTextField(
                                value = maskedLabel,
                                onValueChange = { maskedLabel = it.take(24) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { maskedFocused = it.isFocused },
                                singleLine = true,
                                textStyle = DompetkuTextStyles.InputBody.copy(color = DompetkuColors.TextHeading),
                                cursorBrush = SolidColor(DompetkuColors.PrimaryVibrant),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (maskedLabel.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.link_provider_masked_hint),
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
                    text = stringResource(R.string.link_provider_submit_btn),
                    onClick = {
                        onSubmitLink(
                            provider,
                            accountName,
                            maskedLabel,
                            balanceDigits,
                            successTitle,
                            successSubtitle,
                        )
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
            details = listOf(
                stringResource(R.string.summary_label_pocket) to saved.pocketName,
                stringResource(R.string.summary_label_initial_balance) to RupiahFormat.format(saved.initialBalance),
                stringResource(R.string.summary_label_sync_mode) to stringResource(R.string.pocket_subtitle_manual),
            ),
            primaryButtonText = stringResource(R.string.action_done),
            onPrimaryClick = onSuccessDismissed,
            onDismiss = onSuccessDismissed,
        )
    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 680)
@Composable
private fun LinkProviderPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
        LinkProviderScreen(
            uiState = PocketsUiState(isLoading = false),
            onBackClick = {},
            onSelectProvider = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun LinkProviderPreview360() {
    DompetkuTheme(reduceMotionOverride = true) {
        LinkProviderScreen(
            uiState = PocketsUiState(isLoading = false),
            onBackClick = {},
            onSelectProvider = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun LinkProviderFormPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
        LinkProviderFormScreen(
            uiState = PocketsUiState(isLoading = false),
            providerId = ProvidersCatalog.ID_GOPAY,
            onBackClick = {},
            onSubmitLink = { _, _, _, _, _, _ -> },
            onSuccessDismissed = {},
        )
    }
}

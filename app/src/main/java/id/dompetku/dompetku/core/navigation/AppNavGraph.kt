package id.dompetku.dompetku.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.LocalReduceMotion
import id.dompetku.dompetku.core.theme.amberHeaderGlow
import id.dompetku.dompetku.core.ui.MainScaffold
import id.dompetku.dompetku.core.ui.TabScreenState
import id.dompetku.dompetku.feature.auth.AuthNavEvent
import id.dompetku.dompetku.feature.auth.AuthViewModel
import id.dompetku.dompetku.feature.auth.LoginScreen
import id.dompetku.dompetku.feature.auth.OtpScreen
import id.dompetku.dompetku.feature.cards.AddCardScreen
import id.dompetku.dompetku.feature.cards.CardsScreen
import id.dompetku.dompetku.feature.cards.CardsViewModel
import id.dompetku.dompetku.feature.home.HomeScreen
import id.dompetku.dompetku.feature.home.HomeViewModel
import id.dompetku.dompetku.feature.pin.CreatePinScreen
import id.dompetku.dompetku.feature.pin.EnterPinScreen
import id.dompetku.dompetku.feature.pin.PinNavEvent
import id.dompetku.dompetku.feature.pin.PinViewModel
import id.dompetku.dompetku.feature.pockets.CreatePocketPickerScreen
import id.dompetku.dompetku.feature.pockets.LinkProviderFormScreen
import id.dompetku.dompetku.feature.pockets.LinkProviderScreen
import id.dompetku.dompetku.feature.pockets.PocketDetailScreen
import id.dompetku.dompetku.feature.pockets.PocketFormScreen
import id.dompetku.dompetku.feature.pockets.PocketsScreen
import id.dompetku.dompetku.feature.pockets.PocketsViewModel
import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.feature.profile.ProfileScreen
import id.dompetku.dompetku.feature.transactions.AddTransactionScreen
import id.dompetku.dompetku.feature.transactions.FeaturedCardSummary
import id.dompetku.dompetku.feature.transactions.TransactionHistoryScreen
import id.dompetku.dompetku.feature.transactions.TransactionsScreen
import id.dompetku.dompetku.feature.transactions.TransactionsViewModel
import id.dompetku.dompetku.feature.transactions.TransferScreen

/**
 * NavHost utama dengan aturan redirect sesuai ARSITEKTUR.md bagian 1 & 4:
 * 1. Belum login -> login
 * 2. Sudah login, belum ada PIN di perangkat -> pin/create
 * 3. Sudah login, ada PIN, sesi terkunci (termasuk >= 60 detik di background) -> pin/enter
 * 4. Selainnya -> tab utama (Beranda · Dompet · Transaksi · Kartu · Profile)
 */
@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel = hiltViewModel(),
    pinViewModel: PinViewModel = hiltViewModel(),
    homeViewModel: HomeViewModel = hiltViewModel(),
    pocketsViewModel: PocketsViewModel = hiltViewModel(),
    transactionsViewModel: TransactionsViewModel = hiltViewModel(),
    cardsViewModel: CardsViewModel = hiltViewModel(),
) {
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val pinUiState by pinViewModel.uiState.collectAsStateWithLifecycle()
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val pocketsUiState by pocketsViewModel.uiState.collectAsStateWithLifecycle()
    val transactionsUiState by transactionsViewModel.uiState.collectAsStateWithLifecycle()
    val cardsUiState by cardsViewModel.uiState.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current

    // Tunggu pembacaan awal status PIN dari DataStore agar tidak terjadi kedipan layar.
    val resolvedHasPin = pinUiState.hasPin
    if (resolvedHasPin == null) {
        AppSessionSplash()
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in Routes.bottomTabRoutes

    val initialDestination = remember {
        computeGuardDestination(
            isAuthenticated = authUiState.isAuthenticated,
            hasPin = resolvedHasPin,
            isLocked = pinUiState.isLocked,
        )
    }

    LaunchedEffect(Unit) {
        authViewModel.navEvents.collect { event ->
            when (event) {
                AuthNavEvent.NavigateToOtp -> {
                    navController.navigate(Routes.LOGIN_OTP) {
                        launchSingleTop = true
                    }
                }

                is AuthNavEvent.Authenticated -> {
                    // Mulai ulang seluruh observer Firestore untuk sesi baru agar tidak pernah macet
                    // setelah logout / perpindahan akun.
                    homeViewModel.startObserving()
                    pocketsViewModel.startObservingPockets()
                    transactionsViewModel.startObserving()
                    cardsViewModel.startObserving()

                    val hasPinForUser = pinViewModel.ensurePinBelongsToUser(event.uid)
                    val target = if (hasPinForUser) {
                        if (pinViewModel.uiState.value.isLocked) Routes.PIN_ENTER else Routes.HOME
                    } else {
                        pinViewModel.resetCreateFlow()
                        Routes.PIN_CREATE
                    }
                    navController.navigate(target) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        pinViewModel.navEvents.collect { event ->
            when (event) {
                PinNavEvent.PinCreated -> {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }

                PinNavEvent.PinUnlocked -> {
                    val activeRoute = navController.currentBackStackEntry?.destination?.route
                    if (activeRoute == Routes.PIN_ENTER) {
                        val previousRoute = navController.previousBackStackEntry?.destination?.route
                        if (previousRoute != null && previousRoute != Routes.LOGIN && previousRoute != Routes.LOGIN_OTP) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(Routes.HOME) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }

                PinNavEvent.ForcedSignOut -> {
                    authViewModel.onPinSignOut(forced = true)
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                    pinViewModel.onSignOutHandled()
                }

                PinNavEvent.ForgotPinSignOut -> {
                    authViewModel.onPinSignOut(forced = false)
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                    pinViewModel.onSignOutHandled()
                }
            }
        }
    }

    // Penjaga rute reaktif (termasuk kunci otomatis setelah >= 60 detik di background).
    LaunchedEffect(
        authUiState.isAuthenticated,
        resolvedHasPin,
        pinUiState.isLocked,
        pinUiState.isVerifyingPin,
        pinUiState.isSigningOut,
        currentRoute,
    ) {
        val liveRoute = navController.currentBackStackEntry?.destination?.route ?: return@LaunchedEffect

        when {
            !authUiState.isAuthenticated -> {
                if (pinUiState.isSigningOut) {
                    pinViewModel.onSignOutHandled()
                }
                if (liveRoute != Routes.LOGIN && liveRoute != Routes.LOGIN_OTP) {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            pinUiState.isSigningOut -> Unit

            !resolvedHasPin -> {
                if (!pinUiState.isVerifyingPin && liveRoute != Routes.PIN_CREATE) {
                    pinViewModel.resetCreateFlow()
                    navController.navigate(Routes.PIN_CREATE) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            pinUiState.isLocked -> {
                if (liveRoute != Routes.PIN_ENTER) {
                    if (liveRoute != Routes.LOGIN && liveRoute != Routes.LOGIN_OTP && liveRoute != Routes.PIN_CREATE) {
                        navController.navigate(Routes.PIN_ENTER) {
                            launchSingleTop = true
                        }
                    } else {
                        navController.navigate(Routes.PIN_ENTER) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            }

            else -> {
                if (liveRoute == Routes.PIN_ENTER) {
                    val previousRoute = navController.previousBackStackEntry?.destination?.route
                    if (previousRoute != null && previousRoute != Routes.LOGIN && previousRoute != Routes.LOGIN_OTP) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                } else if (liveRoute == Routes.LOGIN ||
                    liveRoute == Routes.LOGIN_OTP ||
                    liveRoute == Routes.PIN_CREATE
                ) {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    val tabFadeEnter: EnterTransition = if (reduceMotion) EnterTransition.None else fadeIn(tween(180))
    val tabFadeExit: ExitTransition = if (reduceMotion) ExitTransition.None else fadeOut(tween(160))

    val pushEnter: EnterTransition = if (reduceMotion) {
        EnterTransition.None
    } else {
        slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(220))
    }
    val pushExit: ExitTransition = if (reduceMotion) {
        ExitTransition.None
    } else {
        slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 6 } + fadeOut(tween(180))
    }
    val popEnter: EnterTransition = if (reduceMotion) {
        EnterTransition.None
    } else {
        slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 6 } + fadeIn(tween(200))
    }
    val popExit: ExitTransition = if (reduceMotion) {
        ExitTransition.None
    } else {
        slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(180))
    }

    val modalEnter: EnterTransition = if (reduceMotion) {
        EnterTransition.None
    } else {
        slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(220))
    }
    val modalPopExit: ExitTransition = if (reduceMotion) {
        ExitTransition.None
    } else {
        slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 4 } + fadeOut(tween(180))
    }

    val navigateToBottomTab: (String) -> Unit = { targetRoute ->
        if (currentRoute != targetRoute) {
            navController.navigate(targetRoute) {
                popUpTo(Routes.HOME) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val toggleSharedHideBalance: () -> Unit = {
        val nextHidden = !homeUiState.hideBalance
        homeViewModel.setHideBalance(nextHidden)
        pocketsViewModel.setHideBalance(nextHidden)
        cardsViewModel.setHideBalance(nextHidden)
    }

    MainScaffold(
        currentRoute = currentRoute,
        showBottomBar = showBottomBar,
        showHeaderGlow = showBottomBar,
        onTabSelected = { tab -> navigateToBottomTab(tab.route) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = initialDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { tabFadeEnter },
            exitTransition = { tabFadeExit },
            popEnterTransition = { tabFadeEnter },
            popExitTransition = { tabFadeExit },
        ) {
            composable(Routes.LOGIN) {
                LoginScreen(
                    uiState = authUiState,
                    onPhoneDigitsChanged = authViewModel::onPhoneDigitsChanged,
                    onSendOtpClick = authViewModel::sendOtp,
                    onGoogleSignInClick = authViewModel::signInWithGoogle,
                    onRetrySetupClick = authViewModel::retryProfileSetup,
                )
            }
            composable(
                route = Routes.LOGIN_OTP,
                enterTransition = { pushEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { popExit },
            ) {
                OtpScreen(
                    uiState = authUiState,
                    onOtpChanged = authViewModel::onOtpCodeChanged,
                    onConfirmOtpClick = authViewModel::confirmOtp,
                    onResendOtpClick = authViewModel::resendOtp,
                    onRetrySetupClick = authViewModel::retryProfileSetup,
                    onBackClick = {
                        authViewModel.clearOtpAndError()
                        navController.popBackStack()
                    },
                )
            }
            composable(Routes.PIN_CREATE) {
                CreatePinScreen(
                    uiState = pinUiState,
                    onDigitClick = pinViewModel::onCreateDigit,
                    onBackspaceClick = pinViewModel::onCreateBackspace,
                    onBackToStepOne = pinViewModel::onCreateBackToStepOne,
                )
            }
            composable(Routes.PIN_ENTER) {
                var isInitialEntry by remember { mutableStateOf(true) }
                LifecycleResumeEffect(Unit) {
                    pinViewModel.refreshLockoutState(clearInput = isInitialEntry)
                    isInitialEntry = false
                    onPauseOrDispose { }
                }
                EnterPinScreen(
                    uiState = pinUiState,
                    onDigitClick = pinViewModel::onEnterDigit,
                    onBackspaceClick = pinViewModel::onEnterBackspace,
                    onForgotPinClick = pinViewModel::onForgotPinClick,
                    onDismissForgotPin = pinViewModel::dismissForgotPinDialog,
                    onConfirmForgotPin = pinViewModel::confirmForgotPin,
                )
            }

            // Tab 1: Beranda (M6a)
            composable(Routes.HOME) {
                HomeScreen(
                    uiState = homeUiState,
                    onToggleHideBalance = toggleSharedHideBalance,
                    onProfileClick = { navigateToBottomTab(Routes.PROFILE) },
                    onPrimaryPocketClick = { pocketId ->
                        navController.navigate(Routes.pocketDetail(pocketId))
                    },
                    onSeeAllPocketsClick = { navigateToBottomTab(Routes.POCKETS) },
                    onAddPocketClick = {
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.POCKETS_NEW)
                    },
                    onTransferClick = {
                        transactionsViewModel.resetFormState()
                        navController.navigate(Routes.transfer())
                    },
                    onAddIncomeClick = {
                        transactionsViewModel.resetFormState()
                        navController.navigate(Routes.addTransaction(TransactionEntry.TYPE_INCOME))
                    },
                    onAddExpenseClick = {
                        transactionsViewModel.resetFormState()
                        navController.navigate(Routes.addTransaction(TransactionEntry.TYPE_EXPENSE))
                    },
                    onLinkProviderClick = {
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.POCKETS_LINK)
                    },
                    onOpenHistoryClick = {
                        navController.navigate(Routes.transactionHistory())
                    },
                    onRetry = homeViewModel::startObserving,
                )
            }

            // Tab 2: Dompet (M3)
            composable(Routes.POCKETS) {
                PocketsScreen(
                    uiState = pocketsUiState,
                    onSearchQueryChanged = pocketsViewModel::onSearchQueryChanged,
                    onFilterSelected = pocketsViewModel::onFilterSelected,
                    onToggleHideBalance = toggleSharedHideBalance,
                    onAddPocketClick = {
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.POCKETS_NEW)
                    },
                    onLinkProviderClick = {
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.POCKETS_LINK)
                    },
                    onLinkSpecificProviderClick = { providerId ->
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.pocketLinkForm(providerId))
                    },
                    onPocketClick = { pocketId ->
                        navController.navigate(Routes.pocketDetail(pocketId))
                    },
                    onRestorePocket = pocketsViewModel::restorePocket,
                    onOpenHistoryClick = {
                        navController.navigate(Routes.transactionHistory())
                    },
                    onRetry = pocketsViewModel::startObservingPockets,
                    onConsumeArchivedNotice = pocketsViewModel::consumeArchivedNotice,
                )
            }

            // M3: Pemilih "Buat Dompet Baru" (Modal naik dari bawah)
            composable(
                route = Routes.POCKETS_NEW,
                enterTransition = { modalEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { modalPopExit },
            ) {
                CreatePocketPickerScreen(
                    onBackClick = { navController.popBackStack() },
                    onSelectFormType = { typeArg ->
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.pocketForm(typeArg))
                    },
                    onSelectLinkProvider = {
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.POCKETS_LINK)
                    },
                )
            }

            // M3: Form Buat Dompet Baru (Bayar / Nabung / Tunai)
            composable(
                route = Routes.POCKETS_FORM,
                arguments = listOf(navArgument("type") { type = NavType.StringType }),
                enterTransition = { pushEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { popExit },
            ) { entry ->
                val formTypeArg = entry.arguments?.getString("type") ?: PocketsViewModel.FORM_TYPE_REGULAR
                PocketFormScreen(
                    uiState = pocketsUiState,
                    formTypeArg = formTypeArg,
                    editPocketId = null,
                    onBackClick = {
                        pocketsViewModel.clearFormState()
                        navController.popBackStack()
                    },
                    onCreatePocket = pocketsViewModel::createPocket,
                    onUpdatePocket = pocketsViewModel::updatePocket,
                    onSuccessDismissed = {
                        pocketsViewModel.clearFormState()
                        navController.popBackStack(Routes.POCKETS, inclusive = false)
                    },
                )
            }

            // M3: Form Ubah Dompet
            composable(
                route = Routes.POCKETS_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                enterTransition = { pushEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { popExit },
            ) { entry ->
                val editPocketId = entry.arguments?.getString("id")
                PocketFormScreen(
                    uiState = pocketsUiState,
                    formTypeArg = PocketsViewModel.FORM_TYPE_REGULAR,
                    editPocketId = editPocketId,
                    onBackClick = {
                        pocketsViewModel.clearFormState()
                        navController.popBackStack()
                    },
                    onCreatePocket = pocketsViewModel::createPocket,
                    onUpdatePocket = pocketsViewModel::updatePocket,
                    onSuccessDismissed = {
                        pocketsViewModel.clearFormState()
                        navController.popBackStack()
                    },
                )
            }

            // M3: Katalog Hubungkan Provider
            composable(
                route = Routes.POCKETS_LINK,
                enterTransition = { pushEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { popExit },
            ) {
                LinkProviderScreen(
                    uiState = pocketsUiState,
                    onBackClick = { navController.popBackStack() },
                    onSelectProvider = { providerId ->
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.pocketLinkForm(providerId))
                    },
                    onRetry = pocketsViewModel::startObservingPockets,
                )
            }

            // M3: Form Hubungkan Provider Spesifik (Mode Manual)
            composable(
                route = Routes.POCKETS_LINK_FORM,
                arguments = listOf(navArgument("providerId") { type = NavType.StringType }),
                enterTransition = { pushEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { popExit },
            ) { entry ->
                val providerId = entry.arguments?.getString("providerId").orEmpty()
                LinkProviderFormScreen(
                    uiState = pocketsUiState,
                    providerId = providerId,
                    onBackClick = {
                        pocketsViewModel.clearFormState()
                        navController.popBackStack()
                    },
                    onSubmitLink = pocketsViewModel::linkProvider,
                    onSuccessDismissed = {
                        pocketsViewModel.clearFormState()
                        navController.popBackStack(Routes.POCKETS, inclusive = false)
                    },
                )
            }

            // M3: Detail Dompet (terhubung ke transaksi real-time M4)
            composable(
                route = Routes.POCKET_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                enterTransition = { pushEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { popExit },
            ) { entry ->
                val pocketId = entry.arguments?.getString("id").orEmpty()
                val pocketTransactions = remember(pocketId, transactionsUiState.transactions) {
                    transactionsUiState.transactionsForPocket(pocketId)
                }
                PocketDetailScreen(
                    pocketId = pocketId,
                    uiState = pocketsUiState,
                    transactions = pocketTransactions,
                    pocketNames = transactionsUiState.pocketNamesMap,
                    isLoadingTransactions = transactionsUiState.isLoading,
                    onBackClick = { navController.popBackStack() },
                    onToggleHideBalance = toggleSharedHideBalance,
                    onEditPocketClick = { id ->
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.pocketEdit(id))
                    },
                    onArchivePocketConfirmed = { pocket ->
                        pocketsViewModel.archivePocket(pocket) {
                            navController.popBackStack(Routes.POCKETS, inclusive = false)
                        }
                    },
                    onAddIncomeClick = { id ->
                        transactionsViewModel.resetFormState()
                        navController.navigate(Routes.addTransaction(TransactionEntry.TYPE_INCOME, id))
                    },
                    onAddExpenseClick = { id ->
                        transactionsViewModel.resetFormState()
                        navController.navigate(Routes.addTransaction(TransactionEntry.TYPE_EXPENSE, id))
                    },
                    onTransferClick = { id ->
                        transactionsViewModel.resetFormState()
                        navController.navigate(Routes.transfer(id))
                    },
                    onSeeAllHistoryClick = { id ->
                        navController.navigate(Routes.transactionHistory(id))
                    },
                    onRetry = {
                        pocketsViewModel.startObservingPockets()
                        transactionsViewModel.startObserving()
                    },
                )
            }

            // Tab 3: Transaksi (M6b penuh + integrasi Kartu Dompetku real-time M7)
            composable(Routes.TRANSACTIONS) {
                val trxLoadErrorMessage = transactionsUiState.loadErrorRes?.let { stringResource(it) }
                val cardsLoadErrorMessage = cardsUiState.loadErrorRes?.let { stringResource(it) }
                val trxTabState = when {
                    transactionsUiState.isLoading && transactionsUiState.activePockets.isEmpty() ->
                        TabScreenState.Loading
                    trxLoadErrorMessage != null && transactionsUiState.activePockets.isEmpty() ->
                        TabScreenState.Error(trxLoadErrorMessage)
                    else -> TabScreenState.Content
                }
                val liveFeaturedCard = remember(cardsUiState.featuredCard, cardsUiState.allPocketsMap) {
                    cardsUiState.featuredCard?.let { card ->
                        FeaturedCardSummary(
                            holderName = card.holderName,
                            last4 = card.last4,
                            theme = card.theme,
                            pocket = cardsUiState.pocketFor(card),
                        )
                    }
                }
                TransactionsScreen(
                    state = trxTabState,
                    loadErrorMessage = trxLoadErrorMessage,
                    featuredCard = liveFeaturedCard,
                    isCardsLoading = cardsUiState.isLoading,
                    cardsErrorMessage = cardsLoadErrorMessage,
                    fallbackPrimaryPocket = homeUiState.primaryPocket,
                    hideBalance = cardsUiState.hideBalance,
                    onToggleHideBalance = toggleSharedHideBalance,
                    onAddExpenseClick = {
                        transactionsViewModel.resetFormState()
                        navController.navigate(Routes.addTransaction(TransactionEntry.TYPE_EXPENSE))
                    },
                    onAddIncomeClick = {
                        transactionsViewModel.resetFormState()
                        navController.navigate(Routes.addTransaction(TransactionEntry.TYPE_INCOME))
                    },
                    onTransferClick = {
                        transactionsViewModel.resetFormState()
                        navController.navigate(Routes.transfer())
                    },
                    onOpenHistoryClick = {
                        navController.navigate(Routes.transactionHistory())
                    },
                    onLinkProviderClick = {
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.POCKETS_LINK)
                    },
                    onSeeAllCardsClick = { navigateToBottomTab(Routes.CARDS) },
                    onAddCardClick = {
                        cardsViewModel.resetFormState()
                        navController.navigate(Routes.CARDS_ADD)
                    },
                    onOpenPocketClick = { pocketId ->
                        navController.navigate(Routes.pocketDetail(pocketId))
                    },
                    onRetry = {
                        transactionsViewModel.startObserving()
                        cardsViewModel.startObserving()
                    },
                    onRetryCards = cardsViewModel::startObserving,
                )
            }

            // M4: Catat Pemasukan / Pengeluaran (Modal naik dari bawah)
            composable(
                route = Routes.TRANSACTIONS_ADD,
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("pocketId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
                enterTransition = { modalEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { modalPopExit },
            ) { entry ->
                val typeArg = entry.arguments?.getString("type") ?: TransactionEntry.TYPE_EXPENSE
                val pocketIdArg = entry.arguments?.getString("pocketId")
                AddTransactionScreen(
                    initialType = typeArg,
                    initialPocketId = pocketIdArg,
                    uiState = transactionsUiState,
                    onBackClick = {
                        transactionsViewModel.resetFormState()
                        navController.popBackStack()
                    },
                    onClearError = transactionsViewModel::clearFormError,
                    onSubmit = transactionsViewModel::submitIncomeOrExpense,
                    onSuccessDone = {
                        transactionsViewModel.resetFormState()
                        navController.popBackStack()
                    },
                    onAddAnother = transactionsViewModel::resetFormState,
                    onCreatePocketClick = {
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.POCKETS_NEW)
                    },
                    onRetryLoad = transactionsViewModel::startObserving,
                )
            }

            // M4: Riwayat Transaksi
            composable(
                route = Routes.TRANSACTIONS_HISTORY,
                arguments = listOf(
                    navArgument("pocketId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
                enterTransition = { pushEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { popExit },
            ) { entry ->
                val pocketIdArg = entry.arguments?.getString("pocketId")
                TransactionHistoryScreen(
                    initialPocketId = pocketIdArg,
                    uiState = transactionsUiState,
                    onBackClick = { navController.popBackStack() },
                    onSearchQueryChanged = transactionsViewModel::onSearchQueryChanged,
                    onTypeFilterSelected = transactionsViewModel::onTypeFilterSelected,
                    onPocketFilterSelected = transactionsViewModel::onPocketFilterSelected,
                    onRetry = transactionsViewModel::startObserving,
                )
            }

            // M5: Transfer Antar Dompet (Modal naik dari bawah)
            composable(
                route = Routes.TRANSACTIONS_TRANSFER,
                arguments = listOf(
                    navArgument("fromPocketId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
                enterTransition = { modalEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { modalPopExit },
            ) { entry ->
                val fromIdArg = entry.arguments?.getString("fromPocketId")
                TransferScreen(
                    initialFromPocketId = fromIdArg,
                    uiState = transactionsUiState,
                    onBackClick = {
                        transactionsViewModel.resetFormState()
                        navController.popBackStack()
                    },
                    onClearError = transactionsViewModel::clearFormError,
                    onValidateForConfirm = transactionsViewModel::validateTransferForConfirmation,
                    onConfirmTransfer = transactionsViewModel::submitTransfer,
                    onSuccessDone = {
                        transactionsViewModel.resetFormState()
                        navController.popBackStack()
                    },
                    onTransferAgain = transactionsViewModel::resetFormState,
                    onCreatePocketClick = {
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.POCKETS_NEW)
                    },
                    onRetryLoad = transactionsViewModel::startObserving,
                )
            }

            // Tab 4: Kartu (M7)
            composable(Routes.CARDS) {
                CardsScreen(
                    uiState = cardsUiState,
                    onToggleHideBalance = toggleSharedHideBalance,
                    onAddCardClick = {
                        cardsViewModel.resetFormState()
                        navController.navigate(Routes.CARDS_ADD)
                    },
                    onOpenPocketClick = { pocketId ->
                        navController.navigate(Routes.pocketDetail(pocketId))
                    },
                    onDeleteCard = cardsViewModel::deleteCard,
                    onClearActionError = cardsViewModel::clearActionError,
                    onRetry = cardsViewModel::startObserving,
                )
            }

            // M7: Tambah Kartu Baru (Modal naik dari bawah)
            composable(
                route = Routes.CARDS_ADD,
                enterTransition = { modalEnter },
                exitTransition = { pushExit },
                popEnterTransition = { popEnter },
                popExitTransition = { modalPopExit },
            ) {
                AddCardScreen(
                    uiState = cardsUiState,
                    onBackClick = {
                        cardsViewModel.resetFormState()
                        navController.popBackStack()
                    },
                    onClearError = cardsViewModel::clearFormError,
                    onCreateCard = cardsViewModel::createCard,
                    onSuccessDismissed = {
                        cardsViewModel.resetFormState()
                        navController.popBackStack()
                    },
                    onCreatePocketClick = {
                        pocketsViewModel.clearFormState()
                        navController.navigate(Routes.POCKETS_NEW)
                    },
                    onRetryLoad = cardsViewModel::startObserving,
                )
            }

            composable(Routes.PROFILE) { ProfileScreen() }
        }
    }
}

private fun computeGuardDestination(
    isAuthenticated: Boolean,
    hasPin: Boolean,
    isLocked: Boolean,
): String = when {
    !isAuthenticated -> Routes.LOGIN
    !hasPin -> Routes.PIN_CREATE
    isLocked -> Routes.PIN_ENTER
    else -> Routes.HOME
}

@Composable
private fun AppSessionSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .amberHeaderGlow(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_dompetku_logo),
                contentDescription = stringResource(R.string.cd_dompetku_logo),
                modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(DompetkuDimens.SpaceMd))
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = DompetkuColors.Primary,
            )
        }
    }
}

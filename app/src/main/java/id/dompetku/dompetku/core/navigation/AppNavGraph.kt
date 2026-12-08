package id.dompetku.dompetku.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.amberHeaderGlow
import id.dompetku.dompetku.core.ui.MainScaffold
import id.dompetku.dompetku.feature.auth.AuthNavEvent
import id.dompetku.dompetku.feature.auth.AuthViewModel
import id.dompetku.dompetku.feature.auth.LoginScreen
import id.dompetku.dompetku.feature.auth.OtpScreen
import id.dompetku.dompetku.feature.cards.CardsScreen
import id.dompetku.dompetku.feature.home.HomeScreen
import id.dompetku.dompetku.feature.pin.CreatePinScreen
import id.dompetku.dompetku.feature.pin.EnterPinScreen
import id.dompetku.dompetku.feature.pin.PinNavEvent
import id.dompetku.dompetku.feature.pin.PinViewModel
import id.dompetku.dompetku.feature.pockets.PocketsScreen
import id.dompetku.dompetku.feature.profile.ProfileScreen
import id.dompetku.dompetku.feature.transactions.TransactionsScreen

/**
 * NavHost utama dengan aturan redirect sesuai ARSITEKTUR.md bagian 1 & 4:
 * 1. Belum login -> login
 * 2. Sudah login, belum ada PIN di perangkat -> pin/create
 * 3. Sudah login, ada PIN, sesi terkunci (termasuk > 60 detik di background) -> pin/enter
 * 4. Selainnya -> tab utama (Beranda · Dompet · Transaksi · Kartu · Profile)
 */
@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel = hiltViewModel(),
    pinViewModel: PinViewModel = hiltViewModel(),
) {
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val pinUiState by pinViewModel.uiState.collectAsStateWithLifecycle()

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
                        if (previousRoute != null && previousRoute in Routes.bottomTabRoutes) {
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

            // Cegah kedipan ke CreatePinScreen saat proses keluar paksa / Lupa PIN sedang berjalan.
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
                    if (liveRoute in Routes.bottomTabRoutes) {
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
                    if (previousRoute != null && previousRoute in Routes.bottomTabRoutes) {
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

    MainScaffold(
        currentRoute = currentRoute,
        showBottomBar = showBottomBar,
        showHeaderGlow = showBottomBar,
        onTabSelected = { tab ->
            if (currentRoute != tab.route) {
                navController.navigate(tab.route) {
                    popUpTo(Routes.HOME) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = initialDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 180)) },
            popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
            popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 180)) },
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
            composable(Routes.LOGIN_OTP) {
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
            composable(Routes.HOME) { HomeScreen() }
            composable(Routes.POCKETS) { PocketsScreen() }
            composable(Routes.TRANSACTIONS) { TransactionsScreen() }
            composable(Routes.CARDS) { CardsScreen() }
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

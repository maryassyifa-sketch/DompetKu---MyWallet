package id.dompetku.dompetku.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.dompetku.dompetku.core.ui.MainScaffold
import id.dompetku.dompetku.feature.auth.AuthNavEvent
import id.dompetku.dompetku.feature.auth.AuthViewModel
import id.dompetku.dompetku.feature.auth.LoginScreen
import id.dompetku.dompetku.feature.auth.OtpScreen
import id.dompetku.dompetku.feature.cards.CardsScreen
import id.dompetku.dompetku.feature.home.HomeScreen
import id.dompetku.dompetku.feature.pockets.PocketsScreen
import id.dompetku.dompetku.feature.profile.ProfileScreen
import id.dompetku.dompetku.feature.transactions.TransactionsScreen

@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in Routes.bottomTabRoutes

    val initialDestination = remember {
        if (authUiState.isAuthenticated) Routes.HOME else Routes.LOGIN
    }

    LaunchedEffect(Unit) {
        authViewModel.navEvents.collect { event ->
            when (event) {
                AuthNavEvent.NavigateToOtp -> {
                    navController.navigate(Routes.LOGIN_OTP) {
                        launchSingleTop = true
                    }
                }

                AuthNavEvent.Authenticated -> {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    LaunchedEffect(authUiState.isAuthenticated, currentRoute) {
        if (!authUiState.isAuthenticated &&
            currentRoute != null &&
            currentRoute != Routes.LOGIN &&
            currentRoute != Routes.LOGIN_OTP
        ) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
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
                    popUpTo(navController.graph.findStartDestination().id) {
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
                    onBackClick = {
                        authViewModel.clearOtpAndError()
                        navController.popBackStack()
                    },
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

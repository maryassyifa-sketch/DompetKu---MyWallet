package id.dompetku.dompetku.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.dompetku.dompetku.core.ui.MainScaffold
import id.dompetku.dompetku.feature.cards.CardsScreen
import id.dompetku.dompetku.feature.home.HomeScreen
import id.dompetku.dompetku.feature.pockets.PocketsScreen
import id.dompetku.dompetku.feature.profile.ProfileScreen
import id.dompetku.dompetku.feature.transactions.TransactionsScreen

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in Routes.bottomTabRoutes

    MainScaffold(
        currentRoute = currentRoute,
        showBottomBar = showBottomBar,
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
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 180)) },
            popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
            popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 180)) },
        ) {
            composable(Routes.HOME) { HomeScreen() }
            composable(Routes.POCKETS) { PocketsScreen() }
            composable(Routes.TRANSACTIONS) { TransactionsScreen() }
            composable(Routes.CARDS) { CardsScreen() }
            composable(Routes.PROFILE) { ProfileScreen() }
        }
    }
}

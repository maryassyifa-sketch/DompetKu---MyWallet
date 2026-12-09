package id.dompetku.dompetku.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.navigation.Routes
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.dompetkuAmbientBackground

/**
 * Kerangka utama untuk 5 tab Dompetku dengan latar #F9F9F9, gradien 2-warna amber -> off-white
 * yang menembus area status bar edge-to-edge + pola geometris halus, dan AppBottomBar 5 tab.
 */
@Composable
fun MainScaffold(
    currentRoute: String?,
    onTabSelected: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
    showBottomBar: Boolean = true,
    showHeaderGlow: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DompetkuColors.Background)
            .then(
                if (showHeaderGlow) {
                    Modifier.dompetkuAmbientBackground()
                } else {
                    Modifier
                },
            ),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    AppBottomBar(
                        currentRoute = currentRoute,
                        onTabSelected = onTabSelected,
                    )
                }
            },
            content = content,
        )
    }
}

/**
 * Header tab dengan judul ExtraBold rata kiri (32 sp, #000000) di atas gradien amber edge-to-edge,
 * sesuai pengukuran piksel Dompet.jpeg, Transaksi.jpeg, dan Kartu.jpeg.
 */
@Composable
fun TabScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = DompetkuDimens.ScreenPaddingH,
                end = DompetkuDimens.ScreenPaddingH,
                top = DompetkuDimens.HeaderTitleTopOffset,
                bottom = DompetkuDimens.HeaderTitleBottomGap,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = DompetkuTextStyles.ScreenTitle,
            color = DompetkuColors.TextHeading,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DompetkuDimens.HeaderActionGap),
            content = actions,
        )
    }
}

/**
 * Kontainer layar kosong berjudul untuk M0 yang tetap memuat state loading, empty, dan error.
 */
@Composable
fun PlaceholderTabScreen(
    title: String,
    emptyTitle: String,
    emptySubtitle: String,
    modifier: Modifier = Modifier,
    state: TabScreenState = TabScreenState.Empty,
    onRetry: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TabScreenHeader(title = title)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DompetkuDimens.ScreenPaddingH),
        ) {
            when (state) {
                TabScreenState.Loading -> LoadingStateSkeleton()
                TabScreenState.Empty -> EmptyState(
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                )
                is TabScreenState.Error -> ErrorStateCard(
                    message = state.message ?: stringResource(R.string.state_error_default),
                    onRetry = onRetry,
                )
                TabScreenState.Content -> EmptyState(
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                )
            }
        }

        Spacer(modifier = Modifier.height(DompetkuDimens.SectionGap))
    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun MainScaffoldPreview320() {
    DompetkuTheme {
        MainScaffold(
            currentRoute = Routes.POCKETS,
            onTabSelected = {},
        ) { innerPadding ->
            PlaceholderTabScreen(
                title = "Dompet",
                emptyTitle = "Daftar Dompet Belum Tersedia",
                emptySubtitle = "Dompet Utama dan dompet provider akan tampil di sini pada tahap berikutnya.",
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun MainScaffoldPreview360() {
    DompetkuTheme {
        MainScaffold(
            currentRoute = Routes.HOME,
            onTabSelected = {},
        ) { innerPadding ->
            PlaceholderTabScreen(
                title = "Beranda",
                emptyTitle = "Ringkasan Beranda Belum Tersedia",
                emptySubtitle = "Total saldo dan aktivitas terbaru akan tampil di sini pada tahap berikutnya.",
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun MainScaffoldPreview412() {
    DompetkuTheme {
        MainScaffold(
            currentRoute = Routes.TRANSACTIONS,
            onTabSelected = {},
        ) { innerPadding ->
            PlaceholderTabScreen(
                title = "Transaksi",
                emptyTitle = "Menu Transaksi Belum Tersedia",
                emptySubtitle = "Catat pemasukan, pengeluaran, dan transfer antar dompet akan hadir di sini.",
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

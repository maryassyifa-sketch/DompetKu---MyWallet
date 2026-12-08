package id.dompetku.dompetku.feature.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.amberHeaderGlow
import id.dompetku.dompetku.core.ui.PlaceholderTabScreen
import id.dompetku.dompetku.core.ui.TabScreenState

@Composable
fun TransactionsScreen(
    modifier: Modifier = Modifier,
    state: TabScreenState = TabScreenState.Empty,
    onRetry: () -> Unit = {},
) {
    PlaceholderTabScreen(
        title = stringResource(R.string.title_transactions),
        emptyTitle = stringResource(R.string.empty_transactions_title),
        emptySubtitle = stringResource(R.string.empty_transactions_subtitle),
        modifier = modifier,
        state = state,
        onRetry = onRetry,
    )
}

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun TransactionsScreenPreview320() {
    DompetkuTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .amberHeaderGlow(),
        ) {
            TransactionsScreen()
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun TransactionsScreenPreview360() {
    DompetkuTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .amberHeaderGlow(),
        ) {
            TransactionsScreen()
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun TransactionsScreenPreview412() {
    DompetkuTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .amberHeaderGlow(),
        ) {
            TransactionsScreen()
        }
    }
}

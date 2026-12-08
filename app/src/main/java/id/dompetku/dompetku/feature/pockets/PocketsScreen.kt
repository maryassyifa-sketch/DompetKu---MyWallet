package id.dompetku.dompetku.feature.pockets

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
fun PocketsScreen(
    modifier: Modifier = Modifier,
    state: TabScreenState = TabScreenState.Empty,
    onRetry: () -> Unit = {},
) {
    PlaceholderTabScreen(
        title = stringResource(R.string.title_pockets),
        emptyTitle = stringResource(R.string.empty_pockets_title),
        emptySubtitle = stringResource(R.string.empty_pockets_subtitle),
        modifier = modifier,
        state = state,
        onRetry = onRetry,
    )
}

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun PocketsScreenPreview320() {
    DompetkuTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .amberHeaderGlow(),
        ) {
            PocketsScreen()
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PocketsScreenPreview360() {
    DompetkuTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .amberHeaderGlow(),
        ) {
            PocketsScreen()
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun PocketsScreenPreview412() {
    DompetkuTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DompetkuColors.Background)
                .amberHeaderGlow(),
        ) {
            PocketsScreen()
        }
    }
}

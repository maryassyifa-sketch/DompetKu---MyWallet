package id.dompetku.dompetku.feature.transactions

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.amberHeaderGlow
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.softCardShadow
import id.dompetku.dompetku.core.ui.ErrorStateCard
import id.dompetku.dompetku.core.ui.LoadingStateSkeleton
import id.dompetku.dompetku.core.ui.TabScreenHeader
import id.dompetku.dompetku.core.ui.TabScreenState

/**
 * Layar Tab Transaksi untuk Sesi 2 (M4–M5): menyediakan pintu masuk nyata ke
 * Catat Pengeluaran, Catat Pemasukan, Transfer Antar Dompet, dan Riwayat Transaksi.
 * Tata letak penuh sesuai Transaksi.jpeg (grid 4x2 + pil QRIS/Tagih + Kartu Dompetku) dibangun di M6.
 */
@Composable
fun TransactionsScreen(
    modifier: Modifier = Modifier,
    state: TabScreenState = TabScreenState.Content,
    onAddExpenseClick: () -> Unit = {},
    onAddIncomeClick: () -> Unit = {},
    onTransferClick: () -> Unit = {},
    onOpenHistoryClick: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TabScreenHeader(
            title = stringResource(R.string.title_transactions),
            actions = {
                Box(
                    modifier = Modifier
                        .size(DompetkuDimens.IconButtonTouchTarget)
                        .clip(CircleShape)
                        .pressScaleClickable(role = Role.Button, onClick = onOpenHistoryClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_receipt_doc),
                        contentDescription = stringResource(R.string.trx_btn_history),
                        modifier = Modifier.size(26.dp),
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DompetkuDimens.ScreenPaddingH),
            verticalArrangement = Arrangement.spacedBy(DompetkuDimens.SpaceSm),
        ) {
            when (state) {
                TabScreenState.Loading -> LoadingStateSkeleton()
                is TabScreenState.Error -> ErrorStateCard(
                    message = state.message ?: stringResource(R.string.state_error_default),
                    onRetry = onRetry,
                )

                else -> {
                    Text(
                        text = stringResource(R.string.trx_quick_section_title),
                        style = DompetkuTextStyles.SectionTitle,
                        color = DompetkuColors.TextHeading,
                    )
                    Text(
                        text = stringResource(R.string.trx_quick_section_note),
                        style = DompetkuTextStyles.PocketSubtitle,
                        color = DompetkuColors.TextMuted,
                    )
                    Spacer(modifier = Modifier.height(DompetkuDimens.SpaceXxs))

                    TransactionActionCard(
                        iconRes = R.drawable.ic_expense_arrow,
                        iconBg = DompetkuColors.ExpenseContainer,
                        title = stringResource(R.string.trx_btn_add_expense),
                        onClick = onAddExpenseClick,
                    )
                    TransactionActionCard(
                        iconRes = R.drawable.ic_income_arrow,
                        iconBg = DompetkuColors.IncomeContainer,
                        title = stringResource(R.string.trx_btn_add_income),
                        onClick = onAddIncomeClick,
                    )
                    TransactionActionCard(
                        iconRes = R.drawable.ic_transfer_arrows,
                        iconBg = DompetkuColors.AmberSurfaceSoft,
                        title = stringResource(R.string.trx_btn_transfer),
                        onClick = onTransferClick,
                    )
                    TransactionActionCard(
                        iconRes = R.drawable.ic_receipt_doc,
                        iconBg = DompetkuColors.SurfaceInput,
                        title = stringResource(R.string.trx_btn_history),
                        onClick = onOpenHistoryClick,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(DompetkuDimens.SectionGap))
    }
}

@Composable
private fun TransactionActionCard(
    @DrawableRes iconRes: Int,
    iconBg: Color,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(role = Role.Button, onClick = onClick)
            .padding(DompetkuDimens.SpaceMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceMd))
        Text(
            text = title,
            style = DompetkuTextStyles.CardHeader,
            color = DompetkuColors.TextHeading,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "›",
            style = DompetkuTextStyles.PinTitle,
            color = DompetkuColors.TextSecondary,
        )
    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 640)
@Composable
private fun TransactionsScreenPreview320() {
    DompetkuTheme(reduceMotionOverride = true) {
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
    DompetkuTheme(reduceMotionOverride = true) {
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

@Preview(showBackground = true, widthDp = 412, heightDp = 915, fontScale = 1.3f)
@Composable
private fun TransactionsScreenPreview412LargeFont() {
    DompetkuTheme(reduceMotionOverride = true) {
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

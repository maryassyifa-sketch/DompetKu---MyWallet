package id.dompetku.dompetku.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuRadii
import id.dompetku.dompetku.core.theme.DompetkuTextStyles
import id.dompetku.dompetku.core.theme.DompetkuTheme
import id.dompetku.dompetku.core.theme.pressScaleClickable
import id.dompetku.dompetku.core.theme.subtleCardShadow
import id.dompetku.dompetku.core.util.DateFormat
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.data.Categories
import id.dompetku.dompetku.data.model.TransactionEntry

/**
 * Komponen baris transaksi baku untuk Beranda, Riwayat Transaksi, dan Detail Dompet
 * (ARSITEKTUR.md bagian 5).
 */
@Composable
fun TransactionRow(
    transaction: TransactionEntry,
    pocketNames: Map<String, String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    perspectivePocketId: String? = null,
    elevated: Boolean = true,
) {
    val category = Categories.findByKey(transaction.categoryKey)
    val sourcePocketName = pocketNames[transaction.pocketId] ?: stringResource(R.string.summary_label_pocket)
    val destPocketName = transaction.toPocketId?.let { pocketNames[it] } ?: stringResource(R.string.summary_label_pocket)

    val isIncomingTransferForPocket = transaction.type == TransactionEntry.TYPE_TRANSFER &&
        perspectivePocketId != null &&
        transaction.toPocketId == perspectivePocketId

    val iconRes = when (transaction.type) {
        TransactionEntry.TYPE_TRANSFER -> R.drawable.ic_transfer_arrows
        else -> category?.iconRes ?: if (transaction.type == TransactionEntry.TYPE_INCOME) {
            R.drawable.ic_income_arrow
        } else {
            R.drawable.ic_expense_arrow
        }
    }

    val iconBgColor = when {
        transaction.type == TransactionEntry.TYPE_INCOME || isIncomingTransferForPocket -> DompetkuColors.IncomeContainer
        transaction.type == TransactionEntry.TYPE_EXPENSE -> DompetkuColors.ExpenseContainer
        else -> DompetkuColors.AmberSurfaceSoft
    }

    val titleText = when (transaction.type) {
        TransactionEntry.TYPE_TRANSFER -> if (isIncomingTransferForPocket) {
            stringResource(R.string.trx_transfer_in_row_title, sourcePocketName)
        } else {
            stringResource(R.string.trx_transfer_row_title, destPocketName)
        }
        else -> category?.let { stringResource(it.labelRes) }
            ?: if (transaction.type == TransactionEntry.TYPE_INCOME) {
                stringResource(R.string.trx_type_income)
            } else {
                stringResource(R.string.trx_type_expense)
            }
    }

    val subtitleBase = when (transaction.type) {
        TransactionEntry.TYPE_TRANSFER -> if (isIncomingTransferForPocket) {
            stringResource(R.string.trx_transfer_subtitle_to, destPocketName)
        } else {
            stringResource(R.string.trx_transfer_subtitle_from, sourcePocketName)
        }
        else -> sourcePocketName
    }
    val subtitleText = if (!transaction.note.isNullOrBlank()) {
        "$subtitleBase · ${transaction.note}"
    } else {
        subtitleBase
    }

    val amountText = when {
        transaction.type == TransactionEntry.TYPE_INCOME || isIncomingTransferForPocket ->
            RupiahFormat.formatSigned(transaction.amount, isPositive = true)
        transaction.type == TransactionEntry.TYPE_EXPENSE ->
            RupiahFormat.formatSigned(transaction.amount, isPositive = false)
        perspectivePocketId != null ->
            RupiahFormat.formatSigned(transaction.amount, isPositive = false)
        else -> RupiahFormat.format(transaction.amount)
    }

    val amountColor = when {
        transaction.type == TransactionEntry.TYPE_INCOME || isIncomingTransferForPocket -> DompetkuColors.Income
        transaction.type == TransactionEntry.TYPE_EXPENSE -> DompetkuColors.Expense
        perspectivePocketId != null -> DompetkuColors.Expense
        else -> DompetkuColors.TextPrimary
    }

    val relativeTime = DateFormat.formatRelativeDateTime(transaction.occurredAt)

    val containerModifier = if (elevated) {
        modifier
            .fillMaxWidth()
            .subtleCardShadow(shape = DompetkuRadii.CardSmall)
            .clip(DompetkuRadii.CardSmall)
            .background(DompetkuColors.Surface)
            .pressScaleClickable(role = Role.Button, onClick = onClick)
            .padding(DompetkuDimens.SpaceMd)
    } else {
        modifier
            .fillMaxWidth()
            .clip(DompetkuRadii.CardSmall)
            .pressScaleClickable(pressedScale = 0.98f, role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 2.dp)
    }

    Row(
        modifier = containerModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(iconBgColor),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceSm))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleText,
                style = DompetkuTextStyles.PocketBalance,
                color = DompetkuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleText,
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(DompetkuDimens.SpaceXs))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountText,
                style = DompetkuTextStyles.PocketBalance,
                color = amountColor,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = relativeTime,
                style = DompetkuTextStyles.PocketSubtitle,
                color = DompetkuColors.TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TransactionRowPreview() {
    DompetkuTheme {
        Column(
            modifier = Modifier
                .background(DompetkuColors.Background)
                .padding(DompetkuDimens.SpaceMd),
        ) {
            TransactionRow(
                transaction = TransactionEntry(
                    id = "tx1",
                    type = TransactionEntry.TYPE_EXPENSE,
                    amount = 45_000L,
                    pocketId = "main",
                    categoryKey = "makan",
                    note = "Nasi goreng spesial",
                    occurredAt = Timestamp.now(),
                ),
                pocketNames = mapOf("main" to "Dompet Utama"),
                onClick = {},
            )
        }
    }
}

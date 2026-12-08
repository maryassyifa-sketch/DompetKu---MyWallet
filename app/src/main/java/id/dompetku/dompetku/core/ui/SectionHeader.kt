package id.dompetku.dompetku.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.dompetku.dompetku.core.theme.DompetkuColors
import id.dompetku.dompetku.core.theme.DompetkuDimens
import id.dompetku.dompetku.core.theme.DompetkuTextStyles

/**
 * Header seksi dengan judul tebal kiri dan aksi kanan bergaris bawah amber (mis. "Lihat Semua"),
 * meniru gaya Transaksi.jpeg (ARSITEKTUR.md bagian 5).
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = DompetkuTextStyles.SectionTitle,
            color = DompetkuColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = DompetkuTextStyles.ActionLink,
                color = DompetkuColors.TextPrimary,
                maxLines = 1,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .padding(vertical = DompetkuDimens.SpaceXxs)
                    .drawBehind {
                        val strokePx = 2.dp.toPx()
                        val y = size.height + 1.dp.toPx()
                        drawLine(
                            color = DompetkuColors.Primary,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = strokePx,
                        )
                    },
            )
        }
    }
}

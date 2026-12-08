package id.dompetku.dompetku.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DompetkuLightColorScheme = lightColorScheme(
    primary = DompetkuColors.Primary,
    onPrimary = DompetkuColors.OnPrimaryDark,
    primaryContainer = DompetkuColors.AmberSurfaceSoft,
    onPrimaryContainer = DompetkuColors.OnPrimaryDark,
    secondary = DompetkuColors.Promo,
    onSecondary = DompetkuColors.Surface,
    background = DompetkuColors.Background,
    onBackground = DompetkuColors.TextPrimary,
    surface = DompetkuColors.Surface,
    onSurface = DompetkuColors.TextPrimary,
    surfaceVariant = DompetkuColors.SurfaceInput,
    onSurfaceVariant = DompetkuColors.TextMuted,
    outline = DompetkuColors.BorderSubtle,
    outlineVariant = DompetkuColors.Divider,
    error = DompetkuColors.Expense,
    onError = DompetkuColors.Surface,
    errorContainer = DompetkuColors.ExpenseContainer,
    onErrorContainer = DompetkuColors.Expense,
)

/**
 * Tema tunggal mode terang Dompetku sesuai ARSITEKTUR.md (K12) & docs/DESIGN_SPEC.md.
 */
@Composable
fun DompetkuTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DompetkuLightColorScheme,
        typography = DompetkuTypography,
        shapes = DompetkuShapes,
        content = content,
    )
}

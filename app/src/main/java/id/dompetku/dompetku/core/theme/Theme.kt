package id.dompetku.dompetku.core.theme

import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Mengikuti pengaturan sistem "Hapus animasi" (Settings.Global.ANIMATOR_DURATION_SCALE == 0f).
 * Saat true, semua animasi aplikasi memendek menjadi instan / tanpa gerak.
 */
val LocalReduceMotion = compositionLocalOf { false }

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
    reduceMotionOverride: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemReduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = reduceMotionOverride ?: systemReduceMotion

    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        MaterialTheme(
            colorScheme = DompetkuLightColorScheme,
            typography = DompetkuTypography,
            shapes = DompetkuShapes,
            content = content,
        )
    }
}

package id.dompetku.dompetku.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import id.dompetku.dompetku.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

/**
 * Skala tipografi terukur dari screenshot referensi (docs/DESIGN_SPEC.md bagian 3.3).
 */
object DompetkuTextStyles {
    val ScreenTitle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
        color = DompetkuColors.TextHeading,
    )

    val AuthTitle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
        color = DompetkuColors.TextHeading,
    )

    val PinTitle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        color = DompetkuColors.TextHeading,
    )

    val HeroBalance = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
        color = DompetkuColors.OnPrimaryDark,
    )

    val SectionTitle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
        color = DompetkuColors.TextPrimary,
    )

    val CardHeader = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        color = DompetkuColors.TextPrimary,
    )

    val ButtonLabel = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = DompetkuColors.OnPrimaryDark,
    )

    val PocketTitle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = DompetkuColors.TextMuted,
    )

    val ActionLink = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 14.5.sp,
        lineHeight = 18.sp,
        color = DompetkuColors.TextPrimary,
    )

    val InputBody = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        color = DompetkuColors.TextPrimary,
    )

    val PocketBalance = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
        color = DompetkuColors.TextHeading,
    )

    val PillLabel = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        color = DompetkuColors.TextPrimary,
    )

    val NavLabelActive = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 15.sp,
        letterSpacing = (-0.1).sp,
        color = DompetkuColors.TextPrimary,
    )

    val NavLabelInactive = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 13.sp,
        letterSpacing = (-0.1).sp,
        color = DompetkuColors.TextInactiveNav,
    )

    val PocketSubtitle = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = DompetkuColors.TextMuted,
    )

    val TileLabel = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = (-0.1).sp,
        color = DompetkuColors.TextPrimary,
    )

    val BadgeMicro = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.sp,
        lineHeight = 11.sp,
        color = DompetkuColors.BadgeTextAmber,
    )

    val PinDigit = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontFeatureSettings = "tnum",
        color = DompetkuColors.TextPrimary,
    )

    val OtpDigit = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontFeatureSettings = "tnum",
        color = DompetkuColors.TextHeading,
    )
}

val DompetkuTypography = Typography(
    displaySmall = DompetkuTextStyles.ScreenTitle,
    headlineMedium = DompetkuTextStyles.AuthTitle,
    headlineSmall = DompetkuTextStyles.PinTitle,
    titleLarge = DompetkuTextStyles.SectionTitle,
    titleMedium = DompetkuTextStyles.SectionTitle,
    titleSmall = DompetkuTextStyles.CardHeader,
    bodyLarge = DompetkuTextStyles.InputBody,
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = DompetkuColors.TextMuted,
    ),
    bodySmall = DompetkuTextStyles.PocketSubtitle,
    labelLarge = DompetkuTextStyles.ButtonLabel,
    labelMedium = DompetkuTextStyles.PillLabel,
    labelSmall = DompetkuTextStyles.TileLabel,
)

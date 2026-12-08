package id.dompetku.dompetku.core.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import kotlin.math.abs

/**
 * Pemformatan nominal Rupiah IDR dari `Long` tanpa floating point (ARSITEKTUR.md K6).
 */
object RupiahFormat {
    const val MAX_INPUT_DIGITS = 12
    const val MAX_AMOUNT = 999_999_999_999L

    /**
     * Format standar tampilan: `12665045L -> "Rp12.665.045"`, `0L -> "Rp0"`, `-5000L -> "-Rp5.000"`.
     */
    fun format(amount: Long): String {
        val isNegative = amount < 0L
        val digits = if (amount == Long.MIN_VALUE) {
            "9223372036854775808"
        } else {
            abs(amount).toString()
        }
        val grouped = groupThousands(digits)
        return if (isNegative) "-Rp$grouped" else "Rp$grouped"
    }

    /**
     * Format nominal bertanda untuk baris transaksi: `"+Rp50.000"` atau `"-Rp50.000"`.
     */
    fun formatSigned(amount: Long, isPositive: Boolean): String {
        val absFormatted = format(abs(amount))
        return if (isPositive) "+$absFormatted" else "-$absFormatted"
    }

    /**
     * Menyaring digit dari input pengguna (maks 12 digit, tanpa leading zero ganda).
     */
    fun sanitizeInputDigits(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return ""
        val trimmed = digitsOnly.trimStart('0')
        return if (trimmed.isEmpty()) "0" else trimmed.take(MAX_INPUT_DIGITS)
    }

    /**
     * Memformat string digit mentah dengan pemisah ribuan titik: `"12665045" -> "12.665.045"`.
     */
    fun formatRawDigits(digits: String): String {
        if (digits.isEmpty()) return ""
        val clean = digits.filter { it.isDigit() }
        if (clean.isEmpty()) return ""
        return groupThousands(clean)
    }

    /**
     * Mengonversi string digit mentah menjadi `Long` Rupiah aman (>= 0).
     */
    fun parseToLong(raw: String): Long {
        val sanitized = sanitizeInputDigits(raw)
        if (sanitized.isEmpty()) return 0L
        return sanitized.toLongOrNull()?.coerceIn(0L, MAX_AMOUNT) ?: MAX_AMOUNT
    }

    private fun groupThousands(digits: String): String {
        val len = digits.length
        if (len <= 3) return digits
        val sb = StringBuilder(len + (len - 1) / 3)
        val firstGroup = len % 3
        var index = 0
        if (firstGroup > 0) {
            sb.append(digits, 0, firstGroup)
            index = firstGroup
        }
        while (index < len) {
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(digits, index, index + 3)
            index += 3
        }
        return sb.toString()
    }
}

/**
 * VisualTransformation untuk input nominal Rupiah yang langsung menampilkan titik ribuan
 * saat pengguna mengetik tanpa menggeser kursor secara keliru.
 */
class RupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val formatted = RupiahFormat.formatRawDigits(raw)
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (raw.isEmpty()) return 0
                val clamped = offset.coerceIn(0, raw.length)
                var digitsSeen = 0
                for (i in formatted.indices) {
                    if (digitsSeen == clamped) return i
                    if (formatted[i].isDigit()) digitsSeen++
                }
                return formatted.length
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (formatted.isEmpty()) return 0
                val clamped = offset.coerceIn(0, formatted.length)
                return formatted.take(clamped).count { it.isDigit() }.coerceIn(0, raw.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

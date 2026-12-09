package id.dompetku.dompetku

import id.dompetku.dompetku.core.ui.HideBalanceRules
import id.dompetku.dompetku.core.util.RupiahFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class RupiahFormatTest {

    @Test
    fun format_handlesZeroSmallMediumLargeAndNegativeAmounts() {
        assertEquals("Rp0", RupiahFormat.format(0L))
        assertEquals("Rp5", RupiahFormat.format(5L))
        assertEquals("Rp950", RupiahFormat.format(950L))
        assertEquals("Rp3.000", RupiahFormat.format(3_000L))
        assertEquals("Rp150.000", RupiahFormat.format(150_000L))
        assertEquals("Rp12.665.045", RupiahFormat.format(12_665_045L))
        assertEquals("Rp1.000.000.000", RupiahFormat.format(1_000_000_000L))
        assertEquals("-Rp50.000", RupiahFormat.format(-50_000L))
    }

    @Test
    fun formatSigned_formatsIncomeAndExpenseCorrectly() {
        assertEquals("+Rp250.000", RupiahFormat.formatSigned(250_000L, isPositive = true))
        assertEquals("-Rp75.000", RupiahFormat.formatSigned(75_000L, isPositive = false))
        assertEquals("-Rp75.000", RupiahFormat.formatSigned(-75_000L, isPositive = false))
    }

    @Test
    fun sanitizeAndParseInputDigits_stripsNonDigitsLeadingZerosAndCapsMax() {
        assertEquals("", RupiahFormat.sanitizeInputDigits(""))
        assertEquals("", RupiahFormat.sanitizeInputDigits("abc.-"))
        assertEquals("0", RupiahFormat.sanitizeInputDigits("0000"))
        assertEquals("12500", RupiahFormat.sanitizeInputDigits("0012.500"))
        assertEquals("12.500", RupiahFormat.formatRawDigits("12500"))
        assertEquals(12_500L, RupiahFormat.parseToLong("Rp12.500"))
        assertEquals(0L, RupiahFormat.parseToLong(""))
        // Cap 12 digits safely without Long overflow
        assertEquals(RupiahFormat.MAX_AMOUNT, RupiahFormat.parseToLong("99999999999999999"))
    }

    @Test
    fun hideBalanceRules_preservesExactLongPrecisionForLargeRupiahAmounts() {
        // 32-bit Float kehilangan presisi di atas 2^24 (16.777.216); interpolasi Long harus tetap presisi penuh.
        val amountsAboveFloatPrecision = listOf(
            25_000_001L,
            123_456_789L,
            1_000_000_005L,
            999_999_999_999L,
            Long.MAX_VALUE - 7L,
        )
        amountsAboveFloatPrecision.forEach { target ->
            assertEquals(0L, HideBalanceRules.interpolateAmount(0L, target, 0f))
            assertEquals(0L, HideBalanceRules.interpolateAmount(0L, target, -0.5f))
            assertEquals(target, HideBalanceRules.interpolateAmount(0L, target, 1f))
            assertEquals(target, HideBalanceRules.interpolateAmount(0L, target, 1.5f))
            assertEquals("Rp${RupiahFormat.format(target).removePrefix("Rp")}", RupiahFormat.format(HideBalanceRules.interpolateAmount(0L, target, 1f)))
        }
        assertEquals(61_728_395L, HideBalanceRules.interpolateAmount(0L, 123_456_789L, 0.5f))
        assertEquals(150_000L, HideBalanceRules.interpolateAmount(100_000L, 200_000L, 0.5f))
        assertEquals(150_000L, HideBalanceRules.interpolateAmount(200_000L, 100_000L, 0.5f))
        assertEquals("Rp123.456.789", RupiahFormat.format(HideBalanceRules.interpolateAmount(0L, 123_456_789L, 1f)))
    }
}

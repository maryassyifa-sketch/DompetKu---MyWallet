package id.dompetku.dompetku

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
}

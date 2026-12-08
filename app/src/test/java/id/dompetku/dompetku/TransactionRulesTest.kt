package id.dompetku.dompetku

import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.data.repository.InsufficientBalanceException
import id.dompetku.dompetku.data.repository.InvalidTransactionAmountException
import id.dompetku.dompetku.data.repository.InvalidTransactionNoteException
import id.dompetku.dompetku.data.repository.TransactionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class TransactionRulesTest {

    @Test
    fun income_addsExactAmountToBalance() {
        assertEquals(150_000L, TransactionRules.computeIncomeBalance(0L, 150_000L))
        assertEquals(300_000L, TransactionRules.computeIncomeBalance(150_000L, 150_000L))
    }

    @Test
    fun income_rejectsZeroNegativeAndOverflow() {
        listOf(0L, -1L, -50_000L).forEach { bad ->
            try {
                TransactionRules.computeIncomeBalance(10_000L, bad)
                fail("Nominal $bad harus ditolak")
            } catch (_: InvalidTransactionAmountException) {
                // expected
            }
        }
        try {
            TransactionRules.computeIncomeBalance(Long.MAX_VALUE - 10L, 100L)
            fail("Overflow harus ditolak")
        } catch (_: InvalidTransactionAmountException) {
            // expected
        }
    }

    @Test
    fun expense_subtractsExactAmount_allowsExactZeroRemaining() {
        assertEquals(50_000L, TransactionRules.computeExpenseBalance(100_000L, 50_000L, "Dompet Utama"))
        assertEquals(0L, TransactionRules.computeExpenseBalance(50_000L, 50_000L, "Dompet Utama"))
    }

    @Test
    fun expense_rejectsAmountExceedingBalanceWithDetails() {
        try {
            TransactionRules.computeExpenseBalance(
                currentBalance = 25_000L,
                amount = 25_001L,
                pocketName = "GoPay",
            )
            fail("Pengeluaran melebihi saldo harus ditolak")
        } catch (e: InsufficientBalanceException) {
            assertEquals("GoPay", e.pocketName)
            assertEquals(25_000L, e.availableBalance)
            assertEquals(25_001L, e.requestedAmount)
        }
    }

    @Test
    fun expense_rejectsZeroOrNegativeAmount() {
        listOf(0L, -100L).forEach { bad ->
            try {
                TransactionRules.computeExpenseBalance(100_000L, bad, "Dompet Utama")
                fail("Nominal $bad harus ditolak")
            } catch (_: InvalidTransactionAmountException) {
                // expected
            }
        }
    }

    @Test
    fun noteValidation_trimsBlanksAndEnforcesMax100Chars() {
        assertNull(TransactionRules.sanitizeAndValidateNote(null))
        assertNull(TransactionRules.sanitizeAndValidateNote("   "))
        assertEquals("Makan siang", TransactionRules.sanitizeAndValidateNote("  Makan siang  "))

        val exact100 = "a".repeat(TransactionEntry.MAX_NOTE_LENGTH)
        assertEquals(exact100, TransactionRules.sanitizeAndValidateNote(exact100))

        try {
            TransactionRules.sanitizeAndValidateNote("a".repeat(TransactionEntry.MAX_NOTE_LENGTH + 1))
            fail("Catatan > 100 karakter harus ditolak")
        } catch (_: InvalidTransactionNoteException) {
            // expected
        }
    }
}

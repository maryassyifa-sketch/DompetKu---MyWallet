package id.dompetku.dompetku

import com.google.firebase.Timestamp
import id.dompetku.dompetku.data.model.AppUser
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.data.repository.PocketRepository
import id.dompetku.dompetku.data.repository.TransactionRepository
import id.dompetku.dompetku.data.repository.UserRepository
import id.dompetku.dompetku.feature.home.HomeSummaryRules
import id.dompetku.dompetku.feature.home.HomeViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeSummaryTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun totalActiveBalance_sumsOnlyNonArchivedPockets() {
        val pockets = listOf(
            Pocket(id = "main", name = "Dompet Utama", balance = 1_500_000L, primary = true, archived = false),
            Pocket(id = "gopay", name = "GoPay", balance = 250_000L, archived = false),
            Pocket(id = "old", name = "Arsip", balance = 9_999_000L, archived = true),
        )
        assertEquals(1_750_000L, HomeSummaryRules.computeTotalActiveBalance(pockets))
    }

    @Test
    fun totalActiveBalance_handlesEmptyAndClampsNegativeSafely() {
        assertEquals(0L, HomeSummaryRules.computeTotalActiveBalance(emptyList()))
        val corrupted = listOf(
            Pocket(id = "a", balance = -500L, archived = false),
            Pocket(id = "b", balance = 10_000L, archived = false),
        )
        assertEquals(10_000L, HomeSummaryRules.computeTotalActiveBalance(corrupted))
    }

    @Test
    fun selectPrimaryPocket_prefersPrimaryActiveElseFirstActiveElseNull() {
        val secondary = Pocket(id = "s", name = "Tabungan", primary = false, archived = false)
        val primary = Pocket(id = "m", name = "Dompet Utama", primary = true, archived = false)
        val archivedPrimary = Pocket(id = "am", name = "Arsip Utama", primary = true, archived = true)

        assertEquals("m", HomeSummaryRules.selectPrimaryPocket(listOf(secondary, primary))?.id)
        assertEquals("s", HomeSummaryRules.selectPrimaryPocket(listOf(archivedPrimary, secondary))?.id)
        assertNull(HomeSummaryRules.selectPrimaryPocket(listOf(archivedPrimary)))
        assertNull(HomeSummaryRules.selectPrimaryPocket(emptyList()))
    }

    @Test
    fun selectRecentTransactions_sortsDescendingAndCapsAtFive() {
        val txs = (1..8).map { i ->
            TransactionEntry(
                id = "tx_$i",
                amount = i * 10_000L,
                occurredAt = Timestamp(1_700_000_000L + i * 60L, 0),
            )
        }.shuffled()

        val recent = HomeSummaryRules.selectRecentTransactions(txs)
        assertEquals(5, recent.size)
        assertEquals(listOf("tx_8", "tx_7", "tx_6", "tx_5", "tx_4"), recent.map { it.id })
        assertEquals(emptyList<TransactionEntry>(), HomeSummaryRules.selectRecentTransactions(txs, limit = 0))
    }

    @Test
    fun computeUserInitials_handlesMultiWordSingleWordBlankAndPunctuation() {
        assertEquals("MA", HomeSummaryRules.computeUserInitials("Muhammad Arya Syifa"))
        assertEquals("BU", HomeSummaryRules.computeUserInitials("Budi"))
        assertEquals("A", HomeSummaryRules.computeUserInitials("A"))
        assertEquals("DK", HomeSummaryRules.computeUserInitials(""))
        assertEquals("DK", HomeSummaryRules.computeUserInitials("   "))
        assertEquals("DK", HomeSummaryRules.computeUserInitials(null))
        assertEquals("RS", HomeSummaryRules.computeUserInitials("  Rina   Sari! "))
    }

    @Test
    fun homeViewModel_combinesStreamsTogglesHideBalanceAndHandlesErrors() = runTest {
        val mainPocket = Pocket(id = "main", name = "Dompet Utama", balance = 500_000L, primary = true)
        val gopay = Pocket(id = "gopay", name = "GoPay", balance = 120_000L)
        val archived = Pocket(id = "old", name = "Lama", balance = 900_000L, archived = true)
        val txs = (1..7).map { i ->
            TransactionEntry(
                id = "tx_$i",
                type = TransactionEntry.TYPE_EXPENSE,
                amount = 10_000L * i,
                pocketId = "main",
                occurredAt = Timestamp(1_700_000_000L + i * 100L, 0),
            )
        }

        val userRepo = mockk<UserRepository> {
            every { observeCurrentUser() } returns flowOf(AppUser(displayName = "Arya Syifa"))
        }
        val pocketRepo = mockk<PocketRepository> {
            every { observeAllRaw() } returns flowOf(listOf(mainPocket, gopay, archived))
        }
        val txRepo = mockk<TransactionRepository> {
            every { observeAll() } returns flowOf(txs)
        }

        val vm = HomeViewModel(userRepo, pocketRepo, txRepo)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.loadErrorRes)
        assertEquals("AS", state.userInitials)
        assertEquals(620_000L, state.totalBalance)
        assertEquals("main", state.primaryPocket?.id)
        assertEquals(5, state.recentTransactions.size)
        assertEquals("tx_7", state.recentTransactions.first().id)

        assertFalse(state.hideBalance)
        vm.toggleHideBalance()
        assertTrue(vm.uiState.value.hideBalance)
        vm.toggleHideBalance()
        assertFalse(vm.uiState.value.hideBalance)

        // Error path verification
        val failingTxRepo = mockk<TransactionRepository> {
            every { observeAll() } returns flow { throw IllegalStateException("offline") }
        }
        val failingVm = HomeViewModel(userRepo, pocketRepo, failingTxRepo)
        advanceUntilIdle()
        assertFalse(failingVm.uiState.value.isLoading)
        assertNotNull(failingVm.uiState.value.loadErrorRes)
    }
}

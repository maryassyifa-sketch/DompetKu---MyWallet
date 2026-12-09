package id.dompetku.dompetku

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QueryDocumentSnapshot
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Transaction
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.data.repository.InsufficientBalanceException
import id.dompetku.dompetku.data.repository.InvalidTransactionAmountException
import id.dompetku.dompetku.data.repository.InvalidTransactionNoteException
import id.dompetku.dompetku.data.repository.PocketRepository
import id.dompetku.dompetku.data.repository.SamePocketTransferException
import id.dompetku.dompetku.data.repository.TransactionReceipt
import id.dompetku.dompetku.data.repository.TransactionRepository
import id.dompetku.dompetku.data.repository.TransactionRules
import id.dompetku.dompetku.data.repository.UserRepository
import id.dompetku.dompetku.feature.transactions.TransactionsViewModel
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verifyOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    fun transfer_updatesBothBalancesAtomicallyAndPreservesTotalSum() {
        val result = TransactionRules.computeTransferBalances(
            fromPocketId = "main",
            toPocketId = "gopay",
            fromBalance = 500_000L,
            toBalance = 75_000L,
            amount = 150_000L,
            fromPocketName = "Dompet Utama",
        )
        assertEquals(350_000L, result.newFromBalance)
        assertEquals(225_000L, result.newToBalance)
        assertEquals(500_000L + 75_000L, result.newFromBalance + result.newToBalance)
    }

    @Test
    fun transfer_rejectsSamePocketAndBlankIds() {
        listOf(
            "main" to "main",
            "" to "gopay",
            "main" to "",
        ).forEach { (from, to) ->
            try {
                TransactionRules.computeTransferBalances(
                    fromPocketId = from,
                    toPocketId = to,
                    fromBalance = 100_000L,
                    toBalance = 100_000L,
                    amount = 10_000L,
                )
                fail("Transfer $from -> $to harus ditolak")
            } catch (_: SamePocketTransferException) {
                // expected
            }
        }
    }

    @Test
    fun transfer_rejectsInsufficientSourceBalanceAndZeroAmount() {
        try {
            TransactionRules.computeTransferBalances(
                fromPocketId = "main",
                toPocketId = "gopay",
                fromBalance = 50_000L,
                toBalance = 0L,
                amount = 50_001L,
                fromPocketName = "Dompet Utama",
            )
            fail("Saldo asal kurang harus ditolak")
        } catch (e: InsufficientBalanceException) {
            assertEquals("Dompet Utama", e.pocketName)
            assertEquals(50_000L, e.availableBalance)
            assertEquals(50_001L, e.requestedAmount)
        }

        try {
            TransactionRules.computeTransferBalances(
                fromPocketId = "main",
                toPocketId = "gopay",
                fromBalance = 50_000L,
                toBalance = 0L,
                amount = 0L,
            )
            fail("Transfer 0 harus ditolak")
        } catch (_: InvalidTransactionAmountException) {
            // expected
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

    @Test
    fun transferRepository_executesAllReadsBeforeAnyWriteInSingleRunTransaction() = runTest {
        val user = mockk<FirebaseUser> { every { uid } returns "uid_1" }
        val auth = mockk<FirebaseAuth> { every { currentUser } returns user }

        val fromRef = mockk<DocumentReference>()
        val toRef = mockk<DocumentReference>()
        val txRef = mockk<DocumentReference> { every { id } returns "tx_transfer_1" }
        val pocketsCol = mockk<CollectionReference> {
            every { document("main") } returns fromRef
            every { document("gopay") } returns toRef
        }
        val txCol = mockk<CollectionReference> {
            every { document() } returns txRef
        }
        val userDocRef = mockk<DocumentReference> {
            every { collection(UserRepository.COLLECTION_POCKETS) } returns pocketsCol
            every { collection(TransactionRepository.COLLECTION_TRANSACTIONS) } returns txCol
        }
        val usersCol = mockk<CollectionReference> {
            every { document("uid_1") } returns userDocRef
        }

        val fromSnap = mockk<DocumentSnapshot> {
            every { toObject(Pocket::class.java) } returns Pocket(
                id = "main",
                name = "Dompet Utama",
                balance = 300_000L,
                primary = true,
            )
        }
        val toSnap = mockk<DocumentSnapshot> {
            every { toObject(Pocket::class.java) } returns Pocket(
                id = "gopay",
                name = "GoPay",
                balance = 50_000L,
            )
        }

        val firestoreTx = mockk<Transaction>(relaxed = true) {
            every { get(fromRef) } returns fromSnap
            every { get(toRef) } returns toSnap
        }

        val txFunctionSlot = slot<Transaction.Function<TransactionReceipt>>()
        val firestore = mockk<FirebaseFirestore> {
            every { collection(UserRepository.COLLECTION_USERS) } returns usersCol
            every { runTransaction(capture(txFunctionSlot)) } answers {
                val receipt = txFunctionSlot.captured.apply(firestoreTx)
                Tasks.forResult(receipt)
            }
        }

        val repo = TransactionRepository(auth, firestore)
        val receipt = repo.transfer(
            fromPocketId = "main",
            toPocketId = "gopay",
            amount = 100_000L,
            note = "Isi saldo GoPay",
        )

        assertEquals(200_000L, receipt.balanceAfter)
        assertEquals(150_000L, receipt.toBalanceAfter)
        assertEquals("tx_transfer_1", receipt.transactionId)

        // Pastikan SEMUA pembacaan (fromRef & toRef) terjadi SEBELUM penulisan pertama!
        verifyOrder {
            firestoreTx.get(fromRef)
            firestoreTx.get(toRef)
            firestoreTx.set(txRef, any<TransactionEntry>())
            firestoreTx.update(fromRef, match<Map<String, Any>> { it["balance"] == 200_000L })
            firestoreTx.update(toRef, match<Map<String, Any>> { it["balance"] == 150_000L })
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun transactionRepository_ignoresStaleErrorAndSnapshotAfterSignOutAndPropagatesActiveError() = runTest {
        var activeUser: FirebaseUser? = mockk { every { uid } returns "uid_tx_a" }
        val authListenerSlot = slot<FirebaseAuth.AuthStateListener>()
        val auth = mockk<FirebaseAuth>(relaxed = true) {
            every { currentUser } answers { activeUser }
            every { addAuthStateListener(capture(authListenerSlot)) } returns Unit
        }
        val snapshotListenerSlot = slot<EventListener<QuerySnapshot>>()
        val registration = mockk<ListenerRegistration>(relaxed = true)
        val txQuery = mockk<Query> {
            every { addSnapshotListener(capture(snapshotListenerSlot)) } returns registration
        }
        val txCol = mockk<CollectionReference> {
            every {
                orderBy(TransactionRepository.FIELD_OCCURRED_AT, Query.Direction.DESCENDING)
            } returns txQuery
        }
        val userDoc = mockk<DocumentReference> {
            every { collection(TransactionRepository.COLLECTION_TRANSACTIONS) } returns txCol
        }
        val usersCol = mockk<CollectionReference> {
            every { document("uid_tx_a") } returns userDoc
        }
        val firestore = mockk<FirebaseFirestore> {
            every { collection(UserRepository.COLLECTION_USERS) } returns usersCol
        }

        val repo = TransactionRepository(auth, firestore)
        val emissions = mutableListOf<List<TransactionEntry>>()
        var streamError: Throwable? = null

        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            try {
                repo.observeAll().collect { emissions.add(it) }
            } catch (t: Throwable) {
                streamError = t
            }
        }

        // 1. Sign-out race: stale PERMISSION_DENIED and stale snapshot arrive before AuthStateListener detaches.
        activeUser = null
        val staleError = mockk<FirebaseFirestoreException>()
        snapshotListenerSlot.captured.onEvent(null, staleError)

        val staleDoc = mockk<QueryDocumentSnapshot> {
            every { toObject(TransactionEntry::class.java) } returns TransactionEntry(id = "tx_leaked", amount = 50_000L)
        }
        val staleSnap = mockk<QuerySnapshot> {
            every { documents } returns listOf(staleDoc)
        }
        snapshotListenerSlot.captured.onEvent(staleSnap, null)

        authListenerSlot.captured.onAuthStateChanged(auth)

        assertNull("Stale PERMISSION_DENIED after sign-out must NOT close observeAll flow", streamError)
        assertEquals(listOf(emptyList<TransactionEntry>()), emissions)

        // 2. Account switch race: sign in as uid_tx_a, switch to uid_tx_b, old listener receives error.
        val userA = mockk<FirebaseUser> { every { uid } returns "uid_tx_a" }
        val userB = mockk<FirebaseUser> { every { uid } returns "uid_tx_b" }
        val txQueryB = mockk<Query> {
            every { addSnapshotListener(any()) } returns registration
        }
        val txColB = mockk<CollectionReference> {
            every {
                orderBy(TransactionRepository.FIELD_OCCURRED_AT, Query.Direction.DESCENDING)
            } returns txQueryB
        }
        val userDocB = mockk<DocumentReference> {
            every { collection(TransactionRepository.COLLECTION_TRANSACTIONS) } returns txColB
        }
        every { usersCol.document("uid_tx_b") } returns userDocB

        activeUser = userA
        authListenerSlot.captured.onAuthStateChanged(auth)
        val oldListenerA = snapshotListenerSlot.captured

        activeUser = userB
        oldListenerA.onEvent(null, staleError)
        assertNull("Stale error during account switch must NOT close observeAll flow", streamError)

        // 3. Active-user error (UID still matches) MUST still close the flow with error.
        activeUser = userA
        authListenerSlot.captured.onAuthStateChanged(auth)
        val activeError = mockk<FirebaseFirestoreException>()
        snapshotListenerSlot.captured.onEvent(null, activeError)

        assertEquals(activeError, streamError)
        job.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun transactionsViewModel_retainsActivePocketsAndSurfacesLoadErrorOnMidStreamFailure() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val mainPocket = Pocket(id = "main", name = "Dompet Utama", balance = 400_000L, primary = true)
            val txRepo = mockk<TransactionRepository> {
                every { observeAll() } returns flow {
                    emit(emptyList())
                    throw IllegalStateException("offline mid-stream")
                }
            }
            val pocketRepo = mockk<PocketRepository> {
                every { observeAllRaw() } returns flowOf(listOf(mainPocket))
            }

            val vm = TransactionsViewModel(txRepo, pocketRepo)
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isLoading)
            assertEquals(1, vm.uiState.value.activePockets.size)
            assertNotNull(
                "loadErrorRes must be surfaced even when activePockets is already populated",
                vm.uiState.value.loadErrorRes,
            )
        } finally {
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun transactionsViewModel_survivesCombinedSignOutPermissionDeniedRaceAcrossBothRepositories() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            var activeUser: FirebaseUser? = mockk { every { uid } returns "uid_trx_vm_a" }
            val authListeners = mutableListOf<FirebaseAuth.AuthStateListener>()
            val auth = mockk<FirebaseAuth>(relaxed = true) {
                every { currentUser } answers { activeUser }
                every { addAuthStateListener(any()) } answers {
                    authListeners.add(firstArg())
                }
            }

            val txSnapSlot = slot<EventListener<QuerySnapshot>>()
            val pocketSnapSlot = slot<EventListener<QuerySnapshot>>()
            val registration = mockk<ListenerRegistration>(relaxed = true)

            val txQuery = mockk<Query> {
                every { addSnapshotListener(capture(txSnapSlot)) } returns registration
            }
            val txCol = mockk<CollectionReference> {
                every {
                    orderBy(TransactionRepository.FIELD_OCCURRED_AT, Query.Direction.DESCENDING)
                } returns txQuery
            }
            val pocketsCol = mockk<CollectionReference> {
                every { addSnapshotListener(capture(pocketSnapSlot)) } returns registration
            }
            val userDoc = mockk<DocumentReference> {
                every { collection(TransactionRepository.COLLECTION_TRANSACTIONS) } returns txCol
                every { collection(UserRepository.COLLECTION_POCKETS) } returns pocketsCol
            }
            val usersCol = mockk<CollectionReference> {
                every { document("uid_trx_vm_a") } returns userDoc
            }
            val firestore = mockk<FirebaseFirestore> {
                every { collection(UserRepository.COLLECTION_USERS) } returns usersCol
            }

            val vm = TransactionsViewModel(
                transactionRepository = TransactionRepository(auth, firestore),
                pocketRepository = PocketRepository(auth, firestore),
            )
            advanceUntilIdle()

            activeUser = null
            val staleError = mockk<FirebaseFirestoreException>()
            txSnapSlot.captured.onEvent(null, staleError)
            pocketSnapSlot.captured.onEvent(null, staleError)
            authListeners.toList().forEach { it.onAuthStateChanged(auth) }
            advanceUntilIdle()

            assertNull("Combined TransactionsViewModel must NOT enter error state on sign-out race", vm.uiState.value.loadErrorRes)
            assertFalse(vm.uiState.value.isLoading)
            assertEquals(emptyList<Pocket>(), vm.uiState.value.activePockets)
            assertEquals(emptyList<TransactionEntry>(), vm.uiState.value.transactions)
        } finally {
            Dispatchers.resetMain()
        }
    }
}

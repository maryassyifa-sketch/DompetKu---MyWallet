package id.dompetku.dompetku

import com.google.firebase.Timestamp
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
import id.dompetku.dompetku.data.model.AppUser
import id.dompetku.dompetku.data.model.CardItem
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.data.repository.CardRepository
import id.dompetku.dompetku.data.repository.PocketRepository
import id.dompetku.dompetku.data.repository.TransactionRepository
import id.dompetku.dompetku.data.repository.UserRepository
import id.dompetku.dompetku.feature.home.HomeSummaryRules
import id.dompetku.dompetku.feature.home.HomeViewModel
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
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
        vm.setHideBalance(false)
        assertFalse(vm.uiState.value.hideBalance)
        vm.setHideBalance(true)
        assertTrue(vm.uiState.value.hideBalance)

        // Error path verification
        val failingTxRepo = mockk<TransactionRepository> {
            every { observeAll() } returns flow { throw IllegalStateException("offline") }
        }
        val failingVm = HomeViewModel(userRepo, pocketRepo, failingTxRepo)
        advanceUntilIdle()
        assertFalse(failingVm.uiState.value.isLoading)
        assertNotNull(failingVm.uiState.value.loadErrorRes)
    }

    @Test
    fun userRepository_ignoresStalePermissionDeniedAfterSignOut() = runTest {
        var activeUser: FirebaseUser? = mockk { every { uid } returns "uid_a" }
        val authListenerSlot = slot<FirebaseAuth.AuthStateListener>()
        val auth = mockk<FirebaseAuth>(relaxed = true) {
            every { currentUser } answers { activeUser }
            every { addAuthStateListener(capture(authListenerSlot)) } returns Unit
        }
        val snapshotListenerSlot = slot<EventListener<DocumentSnapshot>>()
        val registration = mockk<ListenerRegistration>(relaxed = true)
        val docRef = mockk<DocumentReference> {
            every { addSnapshotListener(capture(snapshotListenerSlot)) } returns registration
        }
        val usersCol = mockk<CollectionReference> {
            every { document("uid_a") } returns docRef
        }
        val firestore = mockk<FirebaseFirestore> {
            every { collection(UserRepository.COLLECTION_USERS) } returns usersCol
        }

        val repo = UserRepository(auth, firestore)
        val emitted = mutableListOf<AppUser?>()
        var streamError: Throwable? = null

        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            try {
                repo.observeCurrentUser().collect { emitted.add(it) }
            } catch (t: Throwable) {
                streamError = t
            }
        }

        // 1. Simulate sign-out race: currentUser becomes null BEFORE AuthStateListener detaches,
        // and Firestore delivers both PERMISSION_DENIED and a stale snapshot on the old listener.
        activeUser = null
        val staleError = mockk<FirebaseFirestoreException>()
        snapshotListenerSlot.captured.onEvent(null, staleError)

        val staleSnap = mockk<DocumentSnapshot> {
            every { toObject(AppUser::class.java) } returns AppUser(displayName = "Bocor Akun Lama")
        }
        snapshotListenerSlot.captured.onEvent(staleSnap, null)

        authListenerSlot.captured.onAuthStateChanged(auth)

        assertNull("Stale listener error after sign-out must NOT kill callbackFlow", streamError)
        assertEquals(listOf<AppUser?>(null), emitted)

        // 2. Account switch race: sign back in as uid_a, switch to uid_b, old listener delivers stale snapshot & error.
        val userA = mockk<FirebaseUser> { every { uid } returns "uid_a" }
        val userB = mockk<FirebaseUser> { every { uid } returns "uid_b" }
        val docRefB = mockk<DocumentReference> {
            every { addSnapshotListener(any()) } returns registration
        }
        every { usersCol.document("uid_b") } returns docRefB

        activeUser = userA
        authListenerSlot.captured.onAuthStateChanged(auth)
        val oldListenerA = snapshotListenerSlot.captured

        activeUser = userB
        oldListenerA.onEvent(staleSnap, null)
        oldListenerA.onEvent(null, staleError)
        assertNull("Stale error during account switch must NOT kill callbackFlow", streamError)
        assertEquals(listOf<AppUser?>(null), emitted)

        // 3. Active-user error (UID still matches) MUST still close the flow with error.
        activeUser = userA
        authListenerSlot.captured.onAuthStateChanged(auth)
        val activeError = mockk<FirebaseFirestoreException>()
        snapshotListenerSlot.captured.onEvent(null, activeError)

        assertEquals(activeError, streamError)
        job.cancel()
    }

    @Test
    fun pocketRepository_ignoresStaleErrorAndSnapshotAfterSignOutAndPropagatesActiveError() = runTest {
        var activeUser: FirebaseUser? = mockk { every { uid } returns "uid_pocket_a" }
        val authListenerSlot = slot<FirebaseAuth.AuthStateListener>()
        val auth = mockk<FirebaseAuth>(relaxed = true) {
            every { currentUser } answers { activeUser }
            every { addAuthStateListener(capture(authListenerSlot)) } returns Unit
        }
        val snapshotListenerSlot = slot<EventListener<QuerySnapshot>>()
        val registration = mockk<ListenerRegistration>(relaxed = true)
        val pocketsCol = mockk<CollectionReference> {
            every { addSnapshotListener(capture(snapshotListenerSlot)) } returns registration
        }
        val userDoc = mockk<DocumentReference> {
            every { collection(UserRepository.COLLECTION_POCKETS) } returns pocketsCol
        }
        val usersCol = mockk<CollectionReference> {
            every { document("uid_pocket_a") } returns userDoc
        }
        val firestore = mockk<FirebaseFirestore> {
            every { collection(UserRepository.COLLECTION_USERS) } returns usersCol
        }

        val repo = PocketRepository(auth, firestore)
        val emissions = mutableListOf<List<Pocket>>()
        var streamError: Throwable? = null

        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            try {
                repo.observeAllRaw().collect { emissions.add(it) }
            } catch (t: Throwable) {
                streamError = t
            }
        }

        // 1. Sign-out race: stale PERMISSION_DENIED and stale snapshot arrive before AuthStateListener detaches.
        activeUser = null
        val staleError = mockk<FirebaseFirestoreException>()
        snapshotListenerSlot.captured.onEvent(null, staleError)

        val staleDoc = mockk<QueryDocumentSnapshot> {
            every { toObject(Pocket::class.java) } returns Pocket(id = "leaked", name = "Rahasia")
        }
        val staleSnap = mockk<QuerySnapshot> {
            every { documents } returns listOf(staleDoc)
        }
        snapshotListenerSlot.captured.onEvent(staleSnap, null)

        authListenerSlot.captured.onAuthStateChanged(auth)

        assertNull("Stale PERMISSION_DENIED after sign-out must NOT close observeAllRaw flow", streamError)
        assertEquals(listOf(emptyList<Pocket>()), emissions)

        // 2. Account switch race: sign back in as uid_pocket_a, then switch to uid_pocket_b before old listener errors.
        val userA = mockk<FirebaseUser> { every { uid } returns "uid_pocket_a" }
        val userB = mockk<FirebaseUser> { every { uid } returns "uid_pocket_b" }
        val pocketsColB = mockk<CollectionReference> {
            every { addSnapshotListener(any()) } returns registration
        }
        val userDocB = mockk<DocumentReference> {
            every { collection(UserRepository.COLLECTION_POCKETS) } returns pocketsColB
        }
        every { usersCol.document("uid_pocket_b") } returns userDocB

        activeUser = userA
        authListenerSlot.captured.onAuthStateChanged(auth)
        val oldListenerA = snapshotListenerSlot.captured

        activeUser = userB
        oldListenerA.onEvent(null, staleError)
        assertNull("Stale error during account switch must NOT close observeAllRaw flow", streamError)

        // 3. Active-user error (UID still matches) MUST still close the flow with error.
        activeUser = userA
        authListenerSlot.captured.onAuthStateChanged(auth)
        val activeError = mockk<FirebaseFirestoreException>()
        snapshotListenerSlot.captured.onEvent(null, activeError)

        assertEquals(activeError, streamError)
        job.cancel()
    }

    @Test
    fun homeViewModel_survivesCombinedSignOutPermissionDeniedRaceAcrossAllRepositories() = runTest {
        var activeUser: FirebaseUser? = mockk { every { uid } returns "uid_home_a" }
        val authListeners = mutableListOf<FirebaseAuth.AuthStateListener>()
        val auth = mockk<FirebaseAuth>(relaxed = true) {
            every { currentUser } answers { activeUser }
            every { addAuthStateListener(any()) } answers {
                authListeners.add(firstArg())
            }
        }

        val userSnapSlot = slot<EventListener<DocumentSnapshot>>()
        val pocketSnapSlot = slot<EventListener<QuerySnapshot>>()
        val txSnapSlot = slot<EventListener<QuerySnapshot>>()
        val registration = mockk<ListenerRegistration>(relaxed = true)

        val pocketsCol = mockk<CollectionReference> {
            every { addSnapshotListener(capture(pocketSnapSlot)) } returns registration
        }
        val txQuery = mockk<Query> {
            every { addSnapshotListener(capture(txSnapSlot)) } returns registration
        }
        val txCol = mockk<CollectionReference> {
            every {
                orderBy(TransactionRepository.FIELD_OCCURRED_AT, Query.Direction.DESCENDING)
            } returns txQuery
        }
        val userDoc = mockk<DocumentReference> {
            every { addSnapshotListener(capture(userSnapSlot)) } returns registration
            every { collection(UserRepository.COLLECTION_POCKETS) } returns pocketsCol
            every { collection(TransactionRepository.COLLECTION_TRANSACTIONS) } returns txCol
        }
        val usersCol = mockk<CollectionReference> {
            every { document("uid_home_a") } returns userDoc
        }
        val firestore = mockk<FirebaseFirestore> {
            every { collection(UserRepository.COLLECTION_USERS) } returns usersCol
        }

        val vm = HomeViewModel(
            userRepository = UserRepository(auth, firestore),
            pocketRepository = PocketRepository(auth, firestore),
            transactionRepository = TransactionRepository(auth, firestore),
        )
        advanceUntilIdle()

        // Sign-out race across ALL three combined streams simultaneously.
        activeUser = null
        val staleError = mockk<FirebaseFirestoreException>()
        userSnapSlot.captured.onEvent(null, staleError)
        pocketSnapSlot.captured.onEvent(null, staleError)
        txSnapSlot.captured.onEvent(null, staleError)
        authListeners.toList().forEach { it.onAuthStateChanged(auth) }
        advanceUntilIdle()

        assertNull("Combined HomeViewModel flow must NOT enter error state on sign-out race", vm.uiState.value.loadErrorRes)
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.activePockets.isEmpty())
        assertTrue(vm.uiState.value.recentTransactions.isEmpty())
        assertNull(vm.uiState.value.user)
    }

    @Test
    fun allRepositories_emitEmptyImmediatelyWhenStartedWhileSignedOut() = runTest {
        val auth = mockk<FirebaseAuth>(relaxed = true) {
            every { currentUser } returns null
        }
        val firestore = mockk<FirebaseFirestore>(relaxed = true)

        val userEmissions = mutableListOf<AppUser?>()
        val pocketEmissions = mutableListOf<List<Pocket>>()
        val txEmissions = mutableListOf<List<TransactionEntry>>()
        val cardEmissions = mutableListOf<List<CardItem>>()

        val userRepo = UserRepository(auth, firestore)
        val pocketRepo = PocketRepository(auth, firestore)
        val txRepo = TransactionRepository(auth, firestore)
        val cardRepo = CardRepository(auth, firestore)

        val j1 = launch(UnconfinedTestDispatcher(testScheduler)) { userRepo.observeCurrentUser().collect { userEmissions.add(it) } }
        val j2 = launch(UnconfinedTestDispatcher(testScheduler)) { pocketRepo.observeAllRaw().collect { pocketEmissions.add(it) } }
        val j3 = launch(UnconfinedTestDispatcher(testScheduler)) { txRepo.observeAll().collect { txEmissions.add(it) } }
        val j4 = launch(UnconfinedTestDispatcher(testScheduler)) { cardRepo.observeAll().collect { cardEmissions.add(it) } }

        assertEquals(listOf<AppUser?>(null), userEmissions)
        assertEquals(listOf(emptyList<Pocket>()), pocketEmissions)
        assertEquals(listOf(emptyList<TransactionEntry>()), txEmissions)
        assertEquals(listOf(emptyList<CardItem>()), cardEmissions)

        // HomeViewModel started while signed out must settle isLoading = false instead of hanging forever.
        val vm = HomeViewModel(userRepo, pocketRepo, txRepo)
        advanceUntilIdle()
        assertFalse("HomeViewModel must not hang in loading when signed out", vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.loadErrorRes)

        j1.cancel()
        j2.cancel()
        j3.cancel()
        j4.cancel()
    }
}

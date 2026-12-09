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
import com.google.firebase.firestore.QueryDocumentSnapshot
import com.google.firebase.firestore.QuerySnapshot
import id.dompetku.dompetku.data.model.AppUser
import id.dompetku.dompetku.data.model.CardItem
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.repository.CardHolderNameTooLongException
import id.dompetku.dompetku.data.repository.CardRepository
import id.dompetku.dompetku.data.repository.CardRules
import id.dompetku.dompetku.data.repository.EmptyCardHolderNameException
import id.dompetku.dompetku.data.repository.InvalidCardLast4Exception
import id.dompetku.dompetku.data.repository.InvalidCardThemeException
import id.dompetku.dompetku.data.repository.MissingCardPocketException
import id.dompetku.dompetku.data.repository.PocketRepository
import id.dompetku.dompetku.data.repository.UserRepository
import id.dompetku.dompetku.feature.cards.CardsViewModel
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CardRulesTest {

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
    fun holderName_trimsAndEnforcesNonEmptyAndMax40Chars() {
        assertEquals("Muhammad Arya Syifa", CardRules.validateHolderName("  Muhammad Arya Syifa  "))
        val exact40 = "A".repeat(CardItem.MAX_HOLDER_NAME_LENGTH)
        assertEquals(exact40, CardRules.validateHolderName(exact40))

        listOf("", "   ").forEach { blank ->
            try {
                CardRules.validateHolderName(blank)
                fail("Nama kosong harus ditolak")
            } catch (_: EmptyCardHolderNameException) {
                // expected
            }
        }

        try {
            CardRules.validateHolderName("A".repeat(CardItem.MAX_HOLDER_NAME_LENGTH + 1))
            fail("Nama > 40 karakter harus ditolak")
        } catch (_: CardHolderNameTooLongException) {
            // expected
        }
    }

    @Test
    fun last4_allowsNullBlankOrExactFourDigitsOnly() {
        assertNull(CardRules.validateLast4(null))
        assertNull(CardRules.validateLast4(""))
        assertNull(CardRules.validateLast4("   "))
        assertEquals("1697", CardRules.validateLast4(" 1697 "))
        assertEquals("0000", CardRules.validateLast4("0000"))

        listOf("1", "12", "123", "12345", "12ab", "12 4", "-123").forEach { bad ->
            try {
                CardRules.validateLast4(bad)
                fail("last4 '$bad' harus ditolak")
            } catch (_: InvalidCardLast4Exception) {
                // expected
            }
        }
    }

    @Test
    fun themeValidation_acceptsCreamYellowDarkAndRejectsOthers() {
        assertEquals("cream", CardRules.validateTheme("CREAM"))
        assertEquals("yellow", CardRules.validateTheme(" yellow "))
        assertEquals("dark", CardRules.validateTheme("dark"))
        assertEquals("cream", CardRules.normalizeThemeOrDefault("unknown"))
        assertEquals("cream", CardRules.normalizeThemeOrDefault(null))

        try {
            CardRules.validateTheme("purple")
            fail("Tema tidak dikenal harus ditolak")
        } catch (_: InvalidCardThemeException) {
            // expected
        }
    }

    @Test
    fun pocketIdValidation_rejectsNullOrBlank() {
        assertEquals("main", CardRules.validatePocketId(" main "))
        listOf(null, "", "   ").forEach { bad ->
            try {
                CardRules.validatePocketId(bad)
                fail("pocketId kosong harus ditolak")
            } catch (_: MissingCardPocketException) {
                // expected
            }
        }
    }

    @Test
    fun cardRepository_createAndDeleteWriteToUsersCardsCollection() = runTest {
        val user = mockk<FirebaseUser> { every { uid } returns "uid_card_1" }
        val auth = mockk<FirebaseAuth> { every { currentUser } returns user }

        val savedSlot = slot<CardItem>()
        val newDocRef = mockk<DocumentReference> {
            every { id } returns "card_new_1"
            every { set(capture(savedSlot)) } returns Tasks.forResult(null)
        }
        val deleteDocRef = mockk<DocumentReference> {
            every { delete() } returns Tasks.forResult(null)
        }
        val cardsCol = mockk<CollectionReference> {
            every { document() } returns newDocRef
            every { document("card_new_1") } returns deleteDocRef
        }
        val userDoc = mockk<DocumentReference> {
            every { collection(CardRepository.COLLECTION_CARDS) } returns cardsCol
        }
        val usersCol = mockk<CollectionReference> {
            every { document("uid_card_1") } returns userDoc
        }
        val firestore = mockk<FirebaseFirestore> {
            every { collection(UserRepository.COLLECTION_USERS) } returns usersCol
        }

        val repo = CardRepository(auth, firestore)
        val created = repo.create(
            holderName = "  Arya Syifa  ",
            pocketId = "main",
            last4 = "1697",
            theme = "yellow",
        )

        assertEquals("card_new_1", created.id)
        assertEquals("Arya Syifa", created.holderName)
        assertEquals("main", created.pocketId)
        assertEquals("1697", created.last4)
        assertEquals("yellow", created.theme)
        assertEquals(created, savedSlot.captured)

        repo.delete("card_new_1")
    }

    @Test
    fun cardsViewModel_validatesFormCreatesCardAndHandlesLoadError() = runTest {
        val mainPocket = Pocket(id = "main", name = "Dompet Utama", balance = 750_000L, primary = true)
        val existingCard = CardItem(
            id = "c1",
            holderName = "Arya Syifa",
            pocketId = "main",
            last4 = "1697",
            theme = CardItem.THEME_CREAM,
        )
        val newCard = CardItem(
            id = "c2",
            holderName = "Arya Tabungan",
            pocketId = "main",
            last4 = "9999",
            theme = CardItem.THEME_DARK,
        )

        val cardRepo = mockk<CardRepository> {
            every { observeAll() } returns flowOf(listOf(existingCard))
            coEvery { create("Arya Tabungan", "main", "9999", CardItem.THEME_DARK) } returns newCard
            coEvery { delete("c1") } returns Unit
            coEvery { delete("c_fail") } throws IllegalStateException("network")
        }
        val pocketRepo = mockk<PocketRepository> {
            every { observeAllRaw() } returns flowOf(listOf(mainPocket))
        }
        val userRepo = mockk<UserRepository> {
            every { observeCurrentUser() } returns flowOf(AppUser(displayName = "Arya Syifa"))
        }

        val vm = CardsViewModel(cardRepo, pocketRepo, userRepo)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertEquals("Arya Syifa", vm.uiState.value.defaultHolderName)
        assertEquals(existingCard, vm.uiState.value.featuredCard)
        assertEquals(750_000L, vm.uiState.value.pocketFor(existingCard)?.balance)

        // Toggle & set hide balance
        assertFalse(vm.uiState.value.hideBalance)
        vm.toggleHideBalance()
        assertTrue(vm.uiState.value.hideBalance)
        vm.setHideBalance(false)
        assertFalse(vm.uiState.value.hideBalance)

        // Invalid form: empty holder name triggers error + shake
        vm.createCard("   ", "main", "1234", CardItem.THEME_CREAM)
        assertEquals(R.string.cards_error_holder_empty, vm.uiState.value.formErrorRes)
        assertEquals(1, vm.uiState.value.formShakeTrigger)

        // Invalid form: partial last4 triggers error + shake
        vm.createCard("Arya", "main", "12", CardItem.THEME_CREAM)
        assertEquals(R.string.cards_error_last4_invalid, vm.uiState.value.formErrorRes)
        assertEquals(2, vm.uiState.value.formShakeTrigger)

        // Valid form submits and sets createdCard
        vm.createCard("Arya Tabungan", "main", "9999", CardItem.THEME_DARK)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.submitSucceeded)
        assertEquals(newCard, vm.uiState.value.createdCard)
        coVerify(exactly = 1) { cardRepo.create("Arya Tabungan", "main", "9999", CardItem.THEME_DARK) }

        // Delete success invokes callback; delete failure sets actionErrorRes
        var deletedCallbackFired = false
        vm.deleteCard("c1") { deletedCallbackFired = true }
        advanceUntilIdle()
        assertTrue(deletedCallbackFired)
        assertNull(vm.uiState.value.actionErrorRes)

        vm.deleteCard("c_fail")
        advanceUntilIdle()
        assertEquals(R.string.cards_error_delete, vm.uiState.value.actionErrorRes)

        // Error stream path
        val failingCardRepo = mockk<CardRepository> {
            every { observeAll() } returns flow { throw IllegalStateException("offline") }
        }
        val failingVm = CardsViewModel(failingCardRepo, pocketRepo, userRepo)
        advanceUntilIdle()
        assertFalse(failingVm.uiState.value.isLoading)
        assertNotNull(failingVm.uiState.value.loadErrorRes)
    }

    @Test
    fun cardRepository_ignoresStalePermissionDeniedAfterSignOut() = runTest {
        var activeUser: FirebaseUser? = mockk { every { uid } returns "uid_card_old" }
        val authListenerSlot = slot<FirebaseAuth.AuthStateListener>()
        val auth = mockk<FirebaseAuth>(relaxed = true) {
            every { currentUser } answers { activeUser }
            every { addAuthStateListener(capture(authListenerSlot)) } returns Unit
        }
        val snapshotListenerSlot = slot<EventListener<QuerySnapshot>>()
        val registration = mockk<ListenerRegistration>(relaxed = true)
        val cardsCol = mockk<CollectionReference> {
            every { addSnapshotListener(capture(snapshotListenerSlot)) } returns registration
        }
        val userDoc = mockk<DocumentReference> {
            every { collection(CardRepository.COLLECTION_CARDS) } returns cardsCol
        }
        val usersCol = mockk<CollectionReference> {
            every { document("uid_card_old") } returns userDoc
        }
        val firestore = mockk<FirebaseFirestore> {
            every { collection(UserRepository.COLLECTION_USERS) } returns usersCol
        }

        val repo = CardRepository(auth, firestore)
        val emissions = mutableListOf<List<CardItem>>()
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
            every { toObject(CardItem::class.java) } returns CardItem(id = "leaked_card", holderName = "Rahasia")
        }
        val staleSnap = mockk<QuerySnapshot> {
            every { documents } returns listOf(staleDoc)
        }
        snapshotListenerSlot.captured.onEvent(staleSnap, null)

        authListenerSlot.captured.onAuthStateChanged(auth)

        assertNull("Stale PERMISSION_DENIED after sign-out must NOT close observeAll flow", streamError)
        assertEquals(listOf(emptyList<CardItem>()), emissions)

        // 2. Account switch race: sign back in as uid_card_old, switch to uid_card_new, old listener delivers stale events.
        val userOld = mockk<FirebaseUser> { every { uid } returns "uid_card_old" }
        val userNew = mockk<FirebaseUser> { every { uid } returns "uid_card_new" }
        val cardsColNew = mockk<CollectionReference> {
            every { addSnapshotListener(any()) } returns registration
        }
        val userDocNew = mockk<DocumentReference> {
            every { collection(CardRepository.COLLECTION_CARDS) } returns cardsColNew
        }
        every { usersCol.document("uid_card_new") } returns userDocNew

        activeUser = userOld
        authListenerSlot.captured.onAuthStateChanged(auth)
        val oldListener = snapshotListenerSlot.captured

        activeUser = userNew
        oldListener.onEvent(staleSnap, null)
        oldListener.onEvent(null, staleError)
        assertNull("Stale error during account switch must NOT close observeAll flow", streamError)
        assertEquals(listOf(emptyList<CardItem>()), emissions)

        // 3. Active-user error (UID still matches) MUST still close the flow with error.
        activeUser = userOld
        authListenerSlot.captured.onAuthStateChanged(auth)
        val activeError = mockk<FirebaseFirestoreException>()
        snapshotListenerSlot.captured.onEvent(null, activeError)

        assertEquals(activeError, streamError)
        job.cancel()
    }

    @Test
    fun cardsViewModel_survivesCombinedSignOutPermissionDeniedRaceAcrossAllRepositories() = runTest {
        var activeUser: FirebaseUser? = mockk { every { uid } returns "uid_cards_a" }
        val authListeners = mutableListOf<FirebaseAuth.AuthStateListener>()
        val auth = mockk<FirebaseAuth>(relaxed = true) {
            every { currentUser } answers { activeUser }
            every { addAuthStateListener(any()) } answers {
                authListeners.add(firstArg())
            }
        }

        val cardSnapSlot = slot<EventListener<QuerySnapshot>>()
        val pocketSnapSlot = slot<EventListener<QuerySnapshot>>()
        val userSnapSlot = slot<EventListener<DocumentSnapshot>>()
        val registration = mockk<ListenerRegistration>(relaxed = true)

        val cardsCol = mockk<CollectionReference> {
            every { addSnapshotListener(capture(cardSnapSlot)) } returns registration
        }
        val pocketsCol = mockk<CollectionReference> {
            every { addSnapshotListener(capture(pocketSnapSlot)) } returns registration
        }
        val userDoc = mockk<DocumentReference> {
            every { addSnapshotListener(capture(userSnapSlot)) } returns registration
            every { collection(CardRepository.COLLECTION_CARDS) } returns cardsCol
            every { collection(UserRepository.COLLECTION_POCKETS) } returns pocketsCol
        }
        val usersCol = mockk<CollectionReference> {
            every { document("uid_cards_a") } returns userDoc
        }
        val firestore = mockk<FirebaseFirestore> {
            every { collection(UserRepository.COLLECTION_USERS) } returns usersCol
        }

        val vm = CardsViewModel(
            cardRepository = CardRepository(auth, firestore),
            pocketRepository = PocketRepository(auth, firestore),
            userRepository = UserRepository(auth, firestore),
        )
        advanceUntilIdle()

        // Sign-out race across ALL three combined streams simultaneously.
        activeUser = null
        val staleError = mockk<FirebaseFirestoreException>()
        cardSnapSlot.captured.onEvent(null, staleError)
        pocketSnapSlot.captured.onEvent(null, staleError)
        userSnapSlot.captured.onEvent(null, staleError)
        authListeners.toList().forEach { it.onAuthStateChanged(auth) }
        advanceUntilIdle()

        assertNull("Combined CardsViewModel flow must NOT enter error state on sign-out race", vm.uiState.value.loadErrorRes)
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.cards.isEmpty())
        assertTrue(vm.uiState.value.activePockets.isEmpty())
        assertEquals("", vm.uiState.value.defaultHolderName)
    }
}

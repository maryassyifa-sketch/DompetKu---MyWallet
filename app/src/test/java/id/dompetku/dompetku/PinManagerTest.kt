package id.dompetku.dompetku

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.LifecycleOwner
import id.dompetku.dompetku.core.security.AppLockObserver
import id.dompetku.dompetku.core.security.PinCipher
import id.dompetku.dompetku.core.security.PinCryptoException
import id.dompetku.dompetku.core.security.PinManager
import id.dompetku.dompetku.core.security.PinVerifyResult
import id.dompetku.dompetku.data.repository.AuthRepository
import id.dompetku.dompetku.feature.pin.CreatePinStep
import id.dompetku.dompetku.feature.pin.PinNavEvent
import id.dompetku.dompetku.feature.pin.PinViewModel
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@OptIn(ExperimentalCoroutinesApi::class)
class PinManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    /**
     * Cipher AES-256-GCM asli di JVM (memakai format payload identik dengan KeystoreCrypto)
     * untuk menguji enkripsi, dekripsi, rotasi kunci, dan kerusakan GCM tag secara nyata.
     */
    private class JvmAesGcmPinCipher : PinCipher {
        private val random = SecureRandom()
        private var key: SecretKey = generateKey()

        override fun encrypt(plaintext: ByteArray): ByteArray {
            val iv = ByteArray(12).also(random::nextBytes)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(plaintext)
            return ByteArray(1 + iv.size + encrypted.size).apply {
                this[0] = iv.size.toByte()
                iv.copyInto(this, 1)
                encrypted.copyInto(this, 1 + iv.size)
            }
        }

        override fun decrypt(payload: ByteArray): ByteArray {
            return try {
                val ivLen = payload[0].toInt() and 0xFF
                val iv = payload.copyOfRange(1, 1 + ivLen)
                val ciphertext = payload.copyOfRange(1 + ivLen, payload.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                cipher.doFinal(ciphertext)
            } catch (e: Exception) {
                throw PinCryptoException("Dekripsi gagal", e)
            }
        }

        override fun resetKey() {
            key = generateKey()
        }

        fun simulateKeyInvalidation() {
            key = generateKey()
        }

        private fun generateKey(): SecretKey {
            val gen = KeyGenerator.getInstance("AES")
            gen.init(256, random)
            return gen.generateKey()
        }
    }

    private fun TestScope.createTestDataStore(name: String = "test_pin"): DataStore<Preferences> {
        val file = File(tempFolder.newFolder(), "$name.preferences_pb")
        return PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { file },
        )
    }

    @Test
    fun setPin_storesEncryptedSaltedHash_neverPlaintext_andVerifiesSuccess() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dataStore = createTestDataStore("set_verify")
        val cipher = JvmAesGcmPinCipher()
        val pinManager = PinManager(
            dataStore = dataStore,
            pinCipher = cipher,
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )

        assertFalse(pinManager.hasPin())
        pinManager.setPin("246810")
        assertTrue(pinManager.hasPin())

        val storedBlob1 = dataStore.data.first()[PinManager.KEY_PIN_BLOB]!!
        assertFalse("PIN asli tidak boleh tersimpan", storedBlob1.contains("246810"))

        // Menyimpan PIN yang sama lagi harus menghasilkan ciphertext berbeda (salt + IV acak)
        pinManager.setPin("246810")
        val storedBlob2 = dataStore.data.first()[PinManager.KEY_PIN_BLOB]!!
        assertNotEquals(storedBlob1, storedBlob2)

        assertEquals(PinVerifyResult.Success, pinManager.verify("246810"))
    }

    @Test
    fun setPin_withProduction100kIterations_verifiesCorrectAndRejectsWrong() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dataStore = createTestDataStore("prod_100k")
        val pinManager = PinManager(
            dataStore = dataStore,
            pinCipher = JvmAesGcmPinCipher(),
            computeDispatcher = dispatcher,
        )

        pinManager.setPin("135790")
        assertEquals(PinVerifyResult.Success, pinManager.verify("135790"))
        assertEquals(
            PinVerifyResult.Wrong(failCount = 1, remainingAttempts = 4),
            pinManager.verify("135791"),
        )
    }

    @Test
    fun setPin_rejectsInvalidPinFormats() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val pinManager = PinManager(
            dataStore = createTestDataStore("invalid_format"),
            pinCipher = JvmAesGcmPinCipher(),
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )

        val invalidPins = listOf("", "12345", "1234567", "12345a", "12 345", "abcdef")
        invalidPins.forEach { badPin ->
            var threw = false
            try {
                pinManager.setPin(badPin)
            } catch (_: IllegalArgumentException) {
                threw = true
            }
            assertTrue("PIN tidak valid '$badPin' harus ditolak", threw)
        }
        assertFalse(pinManager.hasPin())
    }

    @Test
    fun verify_whenNoPinSet_returnsNotSet() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val pinManager = PinManager(
            dataStore = createTestDataStore("not_set"),
            pinCipher = JvmAesGcmPinCipher(),
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )

        assertEquals(PinVerifyResult.NotSet, pinManager.verify("123456"))
    }

    @Test
    fun verify_successAfterFailures_resetsFailCountToZero() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val pinManager = PinManager(
            dataStore = createTestDataStore("reset_fail"),
            pinCipher = JvmAesGcmPinCipher(),
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )
        pinManager.setPin("112233")

        assertEquals(
            PinVerifyResult.Wrong(failCount = 1, remainingAttempts = 4),
            pinManager.verify("000000"),
        )
        assertEquals(
            PinVerifyResult.Wrong(failCount = 2, remainingAttempts = 3),
            pinManager.verify("000000"),
        )
        assertEquals(PinVerifyResult.Success, pinManager.verify("112233"))

        // Setelah sukses, hitungan salah harus mulai dari 1 lagi
        val lockoutState = pinManager.getLockoutState()
        assertEquals(0, lockoutState.failCount)
        assertEquals(PinManager.MAX_ATTEMPTS, lockoutState.remainingAttempts)
        assertEquals(
            PinVerifyResult.Wrong(failCount = 1, remainingAttempts = 4),
            pinManager.verify("999999"),
        )
    }

    @Test
    fun verify_threeFailuresTrigger30sLockout_blocksDuringLockout_andUnlocksAt30s() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var nowMs = 1_000_000L
        val pinManager = PinManager(
            dataStore = createTestDataStore("lockout_30s"),
            pinCipher = JvmAesGcmPinCipher(),
            clock = { nowMs },
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )
        pinManager.setPin("654321")

        assertEquals(
            PinVerifyResult.Wrong(failCount = 1, remainingAttempts = 4),
            pinManager.verify("000001"),
        )
        assertEquals(
            PinVerifyResult.Wrong(failCount = 2, remainingAttempts = 3),
            pinManager.verify("000002"),
        )

        // Salah ke-3 memicu jeda 30 detik
        val thirdResult = pinManager.verify("000003")
        assertEquals(
            PinVerifyResult.LockedOut(remainingMillis = 30_000L, failCount = 3),
            thirdResult,
        )

        // Selama masih terkunci (+15 detik), bahkan PIN benar tetap diblokir dan failCount tidak naik
        nowMs += 15_000L
        assertEquals(
            PinVerifyResult.LockedOut(remainingMillis = 15_000L, failCount = 3),
            pinManager.verify("654321"),
        )

        // Tepat 1 ms sebelum batas 30 detik tetap terkunci
        nowMs += 14_999L
        assertEquals(
            PinVerifyResult.LockedOut(remainingMillis = 1L, failCount = 3),
            pinManager.verify("654321"),
        )

        // Tepat pada 30.000 ms jeda selesai dan PIN benar langsung berhasil
        nowMs += 1L
        assertEquals(PinVerifyResult.Success, pinManager.verify("654321"))
        assertEquals(0, pinManager.getLockoutState().failCount)
    }

    @Test
    fun verify_fiveFailures_exceedsMaxAttempts_andClearsStoredPin() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var nowMs = 5_000_000L
        val pinManager = PinManager(
            dataStore = createTestDataStore("max_attempts"),
            pinCipher = JvmAesGcmPinCipher(),
            clock = { nowMs },
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )
        pinManager.setPin("778899")

        // Percobaan salah 1, 2, 3 (jeda 30 detik)
        assertEquals(PinVerifyResult.Wrong(1, 4), pinManager.verify("000001"))
        assertEquals(PinVerifyResult.Wrong(2, 3), pinManager.verify("000002"))
        assertEquals(PinVerifyResult.LockedOut(30_000L, 3), pinManager.verify("000003"))

        // Lewati jeda 30 detik
        nowMs += 30_000L

        // Percobaan salah ke-4 -> sisa 1 percobaan terakhir
        assertEquals(PinVerifyResult.Wrong(4, 1), pinManager.verify("000004"))

        // Percobaan salah ke-5 -> MaxAttemptsExceeded dan PIN lokal terhapus
        assertEquals(PinVerifyResult.MaxAttemptsExceeded, pinManager.verify("000005"))
        assertFalse(pinManager.hasPin())
        assertEquals(0, pinManager.getLockoutState().failCount)
        assertEquals(0L, pinManager.getLockoutState().remainingLockoutMillis)
    }

    @Test
    fun verify_corruptedKeystoreOrBlob_resetsPinSafelyWithoutCrash() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dataStore = createTestDataStore("corrupted")
        val cipher = JvmAesGcmPinCipher()
        val pinManager = PinManager(
            dataStore = dataStore,
            pinCipher = cipher,
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )

        pinManager.setPin("987654")
        assertTrue(pinManager.hasPin())

        // Simulasikan kunci Keystore tidak valid (mis. perangkat reset screen lock / backup mismatch)
        cipher.simulateKeyInvalidation()

        assertEquals(PinVerifyResult.CorruptedReset, pinManager.verify("987654"))
        assertFalse(pinManager.hasPin())

        // Simulasikan data Base64 rusak di DataStore
        dataStore.edit { it[PinManager.KEY_PIN_BLOB] = "!!!bukan-base64!!!" }
        assertEquals(PinVerifyResult.CorruptedReset, pinManager.verify("987654"))
        assertFalse(pinManager.hasPin())
    }

    @Test
    fun clearPin_removesStoredPinAndLockoutState() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var nowMs = 2_000_000L
        val pinManager = PinManager(
            dataStore = createTestDataStore("clear_pin"),
            pinCipher = JvmAesGcmPinCipher(),
            clock = { nowMs },
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )
        pinManager.setPin("102030")
        pinManager.verify("000001")
        pinManager.verify("000002")
        pinManager.verify("000003")
        assertTrue(pinManager.getLockoutState().isLockedOut)

        pinManager.clearPin()
        assertFalse(pinManager.hasPin())
        assertFalse(pinManager.getLockoutState().isLockedOut)
        assertEquals(0, pinManager.getLockoutState().failCount)
    }

    @Test
    fun appLockObserver_locksOnlyWhenBackgroundedForAtLeast60Seconds() {
        var elapsedMs = 10_000L
        val owner = mockk<LifecycleOwner>(relaxed = true)
        val observer = AppLockObserver(elapsedRealtimeClock = { elapsedMs })

        // Cold launch: mulai dalam keadaan terkunci
        assertTrue(observer.isLocked.value)

        // Setelah dibuka dengan PIN
        observer.unlock()
        assertFalse(observer.isLocked.value)

        // Ke background 59.999 ms -> tetap terbuka
        observer.onStop(owner)
        elapsedMs += 59_999L
        observer.onStart(owner)
        assertFalse(observer.isLocked.value)

        // Ke background tepat 60.000 ms -> otomatis terkunci
        observer.onStop(owner)
        elapsedMs += 60_000L
        observer.onStart(owner)
        assertTrue(observer.isLocked.value)
    }

    @Test
    fun verify_malformedPinWhilePinExists_countsAsWrongAndDoesNotCrash() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val pinManager = PinManager(
            dataStore = createTestDataStore("malformed_verify"),
            pinCipher = JvmAesGcmPinCipher(),
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )
        pinManager.setPin("123456")

        assertEquals(
            PinVerifyResult.Wrong(failCount = 1, remainingAttempts = 4),
            pinManager.verify(""),
        )
        assertEquals(
            PinVerifyResult.Wrong(failCount = 2, remainingAttempts = 3),
            pinManager.verify("123"),
        )
    }

    @Test
    fun verify_clockMovedBackwardsDuringLockout_clampsRemainingTo30Seconds() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var nowMs = 10_000_000L
        val pinManager = PinManager(
            dataStore = createTestDataStore("clock_skew"),
            pinCipher = JvmAesGcmPinCipher(),
            clock = { nowMs },
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )
        pinManager.setPin("445566")
        pinManager.verify("000001")
        pinManager.verify("000002")
        assertEquals(PinVerifyResult.LockedOut(30_000L, 3), pinManager.verify("000003"))

        // Simulasikan jam sistem mundur 1 jam -> sisa jeda tetap dibatasi maks 30 detik
        // dan jangkar lockout disesuaikan agar 30 detik kemudian benar-benar terbuka (tidak terjebak 1 jam).
        nowMs -= 3_600_000L
        val result = pinManager.verify("445566")
        assertEquals(PinVerifyResult.LockedOut(30_000L, 3), result)

        nowMs += 29_999L
        assertEquals(PinVerifyResult.LockedOut(1L, 3), pinManager.verify("445566"))

        nowMs += 1L
        assertEquals(PinVerifyResult.Success, pinManager.verify("445566"))
    }

    @Test
    fun verify_concurrentCalls_areSerializedWithoutLostFailCount() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val pinManager = PinManager(
            dataStore = createTestDataStore("concurrent_verify"),
            pinCipher = JvmAesGcmPinCipher(),
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )
        pinManager.setPin("111111")

        // Jalankan 2 percobaan salah bersamaan -> keduanya harus tercatat sebagai failCount 1 dan 2 (bukan tertimpa)
        val results = listOf(
            async { pinManager.verify("222222") },
            async { pinManager.verify("333333") },
        ).awaitAll()

        val failCounts = results.filterIsInstance<PinVerifyResult.Wrong>().map { it.failCount }.sorted()
        assertEquals(listOf(1, 2), failCounts)
        assertEquals(2, pinManager.getLockoutState().failCount)
    }

    @Test
    fun clearPinIfDifferentUser_preservesSameUserAndClearsOtherUser() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val pinManager = PinManager(
            dataStore = createTestDataStore("owner_uid"),
            pinCipher = JvmAesGcmPinCipher(),
            computeDispatcher = dispatcher,
            iterations = 1_000,
        )
        pinManager.setPin("556677", ownerUid = "uid_user_a")
        assertTrue(pinManager.hasPin())

        // Akun sama -> PIN tetap terjaga
        assertFalse(pinManager.clearPinIfDifferentUser("uid_user_a"))
        assertTrue(pinManager.hasPin())

        // Akun berbeda -> PIN lama wajib dihapus
        assertTrue(pinManager.clearPinIfDifferentUser("uid_user_b"))
        assertFalse(pinManager.hasPin())
    }

    @Test
    fun appLockObserver_negativeElapsedTime_failsClosedToLocked() {
        var elapsedMs = 100_000L
        val owner = mockk<LifecycleOwner>(relaxed = true)
        val observer = AppLockObserver(elapsedRealtimeClock = { elapsedMs })

        observer.unlock()
        assertFalse(observer.isLocked.value)

        observer.onStop(owner)
        elapsedMs = 50_000L // clock anomaly
        observer.onStart(owner)
        assertTrue(observer.isLocked.value)
    }

    @Test
    fun pinViewModel_createPinFlow_handlesMismatchThenSavesAndUnlocks() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val pinManager = PinManager(
                    dataStore = createTestDataStore("vm_create"),
                    pinCipher = JvmAesGcmPinCipher(),
                    computeDispatcher = dispatcher,
                    iterations = 1_000,
                )
                val appLockObserver = AppLockObserver(elapsedRealtimeClock = { 0L })
                val authRepo = mockk<AuthRepository>(relaxed = true) {
                    every { currentUser } returns null
                }
                val vm = PinViewModel(pinManager, appLockObserver, authRepo)
                val events = mutableListOf<PinNavEvent>()
                val collector = backgroundScope.launch { vm.navEvents.collect { events.add(it) } }
                runCurrent()

                // Langkah 1: masukkan 246810
                "246810".forEach { vm.onCreateDigit(it.toString()) }
                advanceTimeBy(200L)
                runCurrent()
                assertEquals(CreatePinStep.CONFIRM_NEW, vm.uiState.value.createStep)
                assertEquals("", vm.uiState.value.createPinInput)

                // Langkah 2: salah konfirmasi -> shake + pesan mismatch, tetap di langkah 2
                "246811".forEach { vm.onCreateDigit(it.toString()) }
                runCurrent()
                assertEquals(CreatePinStep.CONFIRM_NEW, vm.uiState.value.createStep)
                assertEquals(R.string.pin_create_mismatch, vm.uiState.value.createErrorRes)
                assertEquals(1, vm.uiState.value.createShakeTrigger)

                // Langkah 2: konfirmasi benar -> simpan PIN, buka kunci, kirim PinCreated
                "246810".forEach { vm.onCreateDigit(it.toString()) }
                runCurrent()
                advanceUntilIdle()
                assertTrue("Expected hasPin=true, state=${vm.uiState.value}, events=$events", pinManager.hasPin())
                assertFalse(appLockObserver.isLocked.value)
                assertEquals(listOf(PinNavEvent.PinCreated), events)
                collector.cancel()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun pinViewModel_fiveWrongAttempts_triggers30sLockoutRestoresWarningAndForcesSignOut() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                var nowMs = 1_000_000L
                val pinManager = PinManager(
                    dataStore = createTestDataStore("vm_enter_5x"),
                    pinCipher = JvmAesGcmPinCipher(),
                    clock = { nowMs },
                    computeDispatcher = dispatcher,
                    iterations = 1_000,
                )
                pinManager.setPin("123456")

                val appLockObserver = AppLockObserver(elapsedRealtimeClock = { nowMs })
                val authRepo = mockk<AuthRepository>(relaxed = true) {
                    every { currentUser } returns null
                }
                val vm = PinViewModel(pinManager, appLockObserver, authRepo)
                val events = mutableListOf<PinNavEvent>()
                val collector = backgroundScope.launch { vm.navEvents.collect { events.add(it) } }
                runCurrent()

                // Salah 1 & 2
                "000001".forEach { vm.onEnterDigit(it.toString()) }
                runCurrent()
                assertEquals(1, vm.uiState.value.failCount)
                assertEquals(4, vm.uiState.value.remainingAttempts)

                "000002".forEach { vm.onEnterDigit(it.toString()) }
                runCurrent()
                assertEquals(2, vm.uiState.value.failCount)
                assertEquals(3, vm.uiState.value.remainingAttempts)

                // Salah 3 -> jeda 30 detik
                "000003".forEach { vm.onEnterDigit(it.toString()) }
                runCurrent()
                assertTrue(vm.uiState.value.isLockedOut)
                assertEquals(30, vm.uiState.value.lockoutSecondsRemaining)

                // Lewati 30 detik pada clock + scheduler -> lockout selesai dan peringatan sisa 2 percobaan muncul kembali
                nowMs += 30_000L
                advanceTimeBy(1_000L)
                runCurrent()
                assertFalse(vm.uiState.value.isLockedOut)
                assertEquals(R.string.pin_enter_wrong_remaining, vm.uiState.value.enterErrorRes)
                assertEquals(2, vm.uiState.value.enterErrorFormatArg)

                // Salah 4 -> peringatan percobaan terakhir
                "000004".forEach { vm.onEnterDigit(it.toString()) }
                runCurrent()
                assertEquals(4, vm.uiState.value.failCount)
                assertEquals(R.string.pin_enter_last_attempt_warning, vm.uiState.value.enterErrorRes)

                // Salah 5 -> signOut + isSigningOut + PIN terhapus + ForcedSignOut
                "000005".forEach { vm.onEnterDigit(it.toString()) }
                runCurrent()
                advanceUntilIdle()
                assertTrue("Expected isSigningOut=true, state=${vm.uiState.value}, events=$events", vm.uiState.value.isSigningOut)
                assertFalse(pinManager.hasPin())
                verify(exactly = 1) { authRepo.signOut() }
                assertEquals(listOf(PinNavEvent.ForcedSignOut), events)
                collector.cancel()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun pinViewModel_forgotPin_signsOutClearsPinAndEmitsForgotPinSignOut() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val pinManager = PinManager(
                    dataStore = createTestDataStore("vm_forgot"),
                    pinCipher = JvmAesGcmPinCipher(),
                    computeDispatcher = dispatcher,
                    iterations = 1_000,
                )
                pinManager.setPin("123456")

                val appLockObserver = AppLockObserver(elapsedRealtimeClock = { 0L })
                val authRepo = mockk<AuthRepository>(relaxed = true) {
                    every { currentUser } returns null
                }
                val vm = PinViewModel(pinManager, appLockObserver, authRepo)
                val events = mutableListOf<PinNavEvent>()
                val collector = backgroundScope.launch { vm.navEvents.collect { events.add(it) } }
                runCurrent()

                vm.onForgotPinClick()
                assertTrue(vm.uiState.value.showForgotPinDialog)

                vm.confirmForgotPin()
                runCurrent()
                advanceUntilIdle()
                assertFalse(vm.uiState.value.showForgotPinDialog)
                assertTrue(vm.uiState.value.isSigningOut)
                assertFalse("Expected hasPin=false, state=${vm.uiState.value}, events=$events", pinManager.hasPin())
                verify(exactly = 1) { authRepo.signOut() }
                assertEquals(listOf(PinNavEvent.ForgotPinSignOut), events)
                collector.cancel()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }
}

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
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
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
        nowMs -= 3_600_000L
        val result = pinManager.verify("445566")
        assertEquals(PinVerifyResult.LockedOut(30_000L, 3), result)
    }
}

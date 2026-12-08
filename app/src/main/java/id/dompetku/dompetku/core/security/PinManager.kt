package id.dompetku.dompetku.core.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PinLockoutState(
    val failCount: Int,
    val remainingLockoutMillis: Long,
) {
    val isLockedOut: Boolean
        get() = remainingLockoutMillis > 0L

    val remainingAttempts: Int
        get() = (PinManager.MAX_ATTEMPTS - failCount).coerceAtLeast(0)
}

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class Wrong(
        val failCount: Int,
        val remainingAttempts: Int,
    ) : PinVerifyResult

    data class LockedOut(
        val remainingMillis: Long,
        val failCount: Int,
    ) : PinVerifyResult

    data object MaxAttemptsExceeded : PinVerifyResult
    data object NotSet : PinVerifyResult
    data object CorruptedReset : PinVerifyResult
}

/**
 * Mengelola PIN 6 digit lokal di perangkat:
 * - Hash PBKDF2-HMAC-SHA256 (100.000 iterasi, salt acak 16 byte).
 * - Enkripsi `salt + hash` melalui Android Keystore (AES-GCM), disimpan di DataStore lokal.
 * - Perbandingan waktu-konstan (`MessageDigest.isEqual`).
 * - Jeda 30 detik setelah 3 kali salah; hapus PIN & wajib logout setelah 5 kali salah.
 * - PIN asli tidak pernah disimpan, masuk Firestore, ataupun ditulis ke log.
 */
class PinManager(
    private val dataStore: DataStore<Preferences>,
    private val pinCipher: PinCipher,
    private val clock: () -> Long = System::currentTimeMillis,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val iterations: Int = PBKDF2_ITERATIONS,
) {
    private val secureRandom = SecureRandom()
    private val mutex = Mutex()

    val hasPinFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        !prefs[KEY_PIN_BLOB].isNullOrBlank()
    }

    suspend fun hasPin(): Boolean = hasPinFlow.first()

    suspend fun getLockoutState(): PinLockoutState = mutex.withLock {
        val prefs = dataStore.data.first()
        val failCount = prefs[KEY_FAIL_COUNT] ?: 0
        val lockoutUntil = prefs[KEY_LOCKOUT_UNTIL_MS] ?: 0L
        val remaining = resolveRemainingLockoutLocked(lockoutUntil, clock())
        PinLockoutState(
            failCount = failCount,
            remainingLockoutMillis = remaining,
        )
    }

    suspend fun setPin(pin: String, ownerUid: String? = null) = mutex.withLock {
        require(isValidPinFormat(pin)) { "PIN harus tepat 6 digit angka" }

        val encodedBlob = withContext(computeDispatcher) {
            val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
            val hash = deriveHash(pin, salt)
            val plainPayload = ByteArray(SALT_BYTES + HASH_BYTES).apply {
                salt.copyInto(this, destinationOffset = 0)
                hash.copyInto(this, destinationOffset = SALT_BYTES)
            }
            try {
                val encrypted = try {
                    pinCipher.encrypt(plainPayload)
                } catch (_: PinCryptoException) {
                    // Jika kunci Keystore sempat tidak valid, buat ulang kunci baru lalu enkripsi ulang.
                    pinCipher.resetKey()
                    pinCipher.encrypt(plainPayload)
                }
                Base64.getEncoder().encodeToString(encrypted)
            } finally {
                plainPayload.fill(0)
                hash.fill(0)
            }
        }

        dataStore.edit { prefs ->
            prefs[KEY_PIN_BLOB] = encodedBlob
            prefs[KEY_FAIL_COUNT] = 0
            prefs[KEY_LOCKOUT_UNTIL_MS] = 0L
            if (!ownerUid.isNullOrBlank()) {
                prefs[KEY_OWNER_UID] = ownerUid
            } else {
                prefs.remove(KEY_OWNER_UID)
            }
        }
    }

    /**
     * Menghapus PIN lokal jika tersimpan untuk akun Firebase lain agar pergantian akun
     * di perangkat yang sama selalu meminta pembuatan PIN baru.
     */
    suspend fun clearPinIfDifferentUser(uid: String): Boolean = mutex.withLock {
        val prefs = dataStore.data.first()
        val storedOwner = prefs[KEY_OWNER_UID]
        if (!storedOwner.isNullOrBlank() && storedOwner != uid) {
            clearPinLocked()
            return@withLock true
        }
        false
    }

    suspend fun verify(pin: String): PinVerifyResult = mutex.withLock {
        val prefs = dataStore.data.first()
        val now = clock()
        val failCount = prefs[KEY_FAIL_COUNT] ?: 0
        val lockoutUntil = prefs[KEY_LOCKOUT_UNTIL_MS] ?: 0L

        val remainingLockout = resolveRemainingLockoutLocked(lockoutUntil, now)
        if (remainingLockout > 0L) {
            return@withLock PinVerifyResult.LockedOut(
                remainingMillis = remainingLockout,
                failCount = failCount,
            )
        }

        val encodedBlob = prefs[KEY_PIN_BLOB]
        if (encodedBlob.isNullOrBlank()) {
            return@withLock PinVerifyResult.NotSet
        }

        val decryptedPayload = try {
            withContext(computeDispatcher) {
                val rawCiphertext = Base64.getDecoder().decode(encodedBlob)
                pinCipher.decrypt(rawCiphertext)
            }
        } catch (_: Exception) {
            clearPinLocked()
            pinCipher.resetKey()
            return@withLock PinVerifyResult.CorruptedReset
        }

        if (decryptedPayload.size != SALT_BYTES + HASH_BYTES) {
            decryptedPayload.fill(0)
            clearPinLocked()
            return@withLock PinVerifyResult.CorruptedReset
        }

        val isMatch = try {
            if (!isValidPinFormat(pin)) {
                false
            } else {
                withContext(computeDispatcher) {
                    val storedSalt = decryptedPayload.copyOfRange(0, SALT_BYTES)
                    val storedHash = decryptedPayload.copyOfRange(SALT_BYTES, SALT_BYTES + HASH_BYTES)
                    val candidateHash = deriveHash(pin, storedSalt)
                    try {
                        MessageDigest.isEqual(storedHash, candidateHash)
                    } finally {
                        storedHash.fill(0)
                        candidateHash.fill(0)
                    }
                }
            }
        } finally {
            decryptedPayload.fill(0)
        }

        if (isMatch) {
            dataStore.edit { mutablePrefs ->
                mutablePrefs[KEY_FAIL_COUNT] = 0
                mutablePrefs[KEY_LOCKOUT_UNTIL_MS] = 0L
            }
            return@withLock PinVerifyResult.Success
        }

        val newFailCount = failCount + 1
        when {
            newFailCount >= MAX_ATTEMPTS -> {
                clearPinLocked()
                PinVerifyResult.MaxAttemptsExceeded
            }

            newFailCount == LOCKOUT_TRIGGER_ATTEMPTS -> {
                val newLockoutUntil = clock() + LOCKOUT_DURATION_MS
                dataStore.edit { mutablePrefs ->
                    mutablePrefs[KEY_FAIL_COUNT] = newFailCount
                    mutablePrefs[KEY_LOCKOUT_UNTIL_MS] = newLockoutUntil
                }
                PinVerifyResult.LockedOut(
                    remainingMillis = LOCKOUT_DURATION_MS,
                    failCount = newFailCount,
                )
            }

            else -> {
                dataStore.edit { mutablePrefs ->
                    mutablePrefs[KEY_FAIL_COUNT] = newFailCount
                    mutablePrefs[KEY_LOCKOUT_UNTIL_MS] = 0L
                }
                PinVerifyResult.Wrong(
                    failCount = newFailCount,
                    remainingAttempts = MAX_ATTEMPTS - newFailCount,
                )
            }
        }
    }

    suspend fun clearPin() = mutex.withLock {
        clearPinLocked()
    }

    private suspend fun clearPinLocked() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_PIN_BLOB)
            prefs.remove(KEY_FAIL_COUNT)
            prefs.remove(KEY_LOCKOUT_UNTIL_MS)
            prefs.remove(KEY_OWNER_UID)
        }
    }

    /**
     * Menghitung sisa waktu jeda. Jika jam sistem sempat dimundurkan saat jeda aktif,
     * jangkar `KEY_LOCKOUT_UNTIL_MS` ikut disesuaikan ke `nowMs + 30 detik` agar pengguna
     * tidak terjebak jeda tanpa batas.
     */
    private suspend fun resolveRemainingLockoutLocked(lockoutUntilMs: Long, nowMs: Long): Long {
        if (lockoutUntilMs <= 0L || nowMs >= lockoutUntilMs) return 0L
        val diff = lockoutUntilMs - nowMs
        if (diff > LOCKOUT_DURATION_MS) {
            val clampedUntil = nowMs + LOCKOUT_DURATION_MS
            dataStore.edit { mutablePrefs ->
                mutablePrefs[KEY_LOCKOUT_UNTIL_MS] = clampedUntil
            }
            return LOCKOUT_DURATION_MS
        }
        return diff
    }

    private fun deriveHash(pin: String, salt: ByteArray): ByteArray {
        val pinChars = pin.toCharArray()
        val spec = PBEKeySpec(pinChars, salt, iterations, HASH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            pinChars.fill('\u0000')
        }
    }

    companion object {
        const val PIN_LENGTH = 6
        const val MAX_ATTEMPTS = 5
        const val LOCKOUT_TRIGGER_ATTEMPTS = 3
        const val LOCKOUT_DURATION_MS = 30_000L

        private const val SALT_BYTES = 16
        private const val HASH_BITS = 256
        private const val HASH_BYTES = HASH_BITS / 8
        private const val PBKDF2_ITERATIONS = 100_000
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"

        internal val KEY_PIN_BLOB = stringPreferencesKey("pin_blob_v1")
        internal val KEY_FAIL_COUNT = intPreferencesKey("pin_fail_count")
        internal val KEY_LOCKOUT_UNTIL_MS = longPreferencesKey("pin_lockout_until_ms")
        internal val KEY_OWNER_UID = stringPreferencesKey("pin_owner_uid")

        fun isValidPinFormat(pin: String): Boolean {
            return pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }
        }
    }
}

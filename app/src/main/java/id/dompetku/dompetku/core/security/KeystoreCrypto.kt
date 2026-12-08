package id.dompetku.dompetku.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Antarmuka enkripsi lokal agar PinManager dapat diuji penuh pada JVM unit test.
 */
interface PinCipher {
    fun encrypt(plaintext: ByteArray): ByteArray
    fun decrypt(payload: ByteArray): ByteArray
    fun resetKey() {}
}

class PinCryptoException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Enkripsi AES-256-GCM memakai kunci di Android Keystore.
 * Kunci tidak pernah meninggalkan Keystore perangkat (ARSITEKTUR.md K4 & bagian 7 - F02).
 */
@Singleton
class KeystoreCrypto @Inject constructor() : PinCipher {

    @Synchronized
    override fun encrypt(plaintext: ByteArray): ByteArray {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plaintext)
            ByteArray(1 + iv.size + encrypted.size).apply {
                this[0] = iv.size.toByte()
                iv.copyInto(this, destinationOffset = 1)
                encrypted.copyInto(this, destinationOffset = 1 + iv.size)
            }
        } catch (e: GeneralSecurityException) {
            throw PinCryptoException("Gagal mengenkripsi data PIN", e)
        } catch (e: Exception) {
            throw PinCryptoException("Kesalahan tidak terduga saat enkripsi PIN", e)
        }
    }

    @Synchronized
    override fun decrypt(payload: ByteArray): ByteArray {
        return try {
            if (payload.size < MIN_PAYLOAD_BYTES) {
                throw PinCryptoException("Format payload PIN tidak valid")
            }
            val ivLength = payload[0].toInt() and 0xFF
            if (ivLength !in MIN_IV_BYTES..MAX_IV_BYTES || payload.size <= 1 + ivLength + GCM_TAG_BYTES) {
                throw PinCryptoException("Panjang IV tidak valid")
            }
            val iv = payload.copyOfRange(1, 1 + ivLength)
            val ciphertext = payload.copyOfRange(1 + ivLength, payload.size)

            val secretKey = getExistingSecretKey()
                ?: throw PinCryptoException("Kunci Keystore tidak ditemukan")

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (e: PinCryptoException) {
            throw e
        } catch (e: GeneralSecurityException) {
            throw PinCryptoException("Gagal mendekripsi data PIN", e)
        } catch (e: Exception) {
            throw PinCryptoException("Kesalahan tidak terduga saat dekripsi PIN", e)
        }
    }

    @Synchronized
    override fun resetKey() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
    }

    private fun getExistingSecretKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!keyStore.containsAlias(KEY_ALIAS)) return null
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateSecretKey(): SecretKey {
        getExistingSecretKey()?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(AES_KEY_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "dompetku_pin_aes_gcm_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val AES_KEY_BITS = 256
        private const val GCM_TAG_BITS = 128
        private const val GCM_TAG_BYTES = GCM_TAG_BITS / 8
        private const val MIN_IV_BYTES = 12
        private const val MAX_IV_BYTES = 16
        private const val MIN_PAYLOAD_BYTES = 1 + MIN_IV_BYTES + GCM_TAG_BYTES + 1
    }
}

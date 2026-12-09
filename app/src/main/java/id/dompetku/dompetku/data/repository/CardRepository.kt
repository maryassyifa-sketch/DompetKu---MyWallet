package id.dompetku.dompetku.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import id.dompetku.dompetku.data.model.CardItem
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

class EmptyCardHolderNameException : IllegalArgumentException("Nama pemilik kartu wajib diisi")

class CardHolderNameTooLongException : IllegalArgumentException("Nama pemilik kartu maksimal 40 karakter")

class InvalidCardLast4Exception : IllegalArgumentException("Label 4 digit harus tepat 4 angka atau kosong")

class InvalidCardThemeException(val theme: String) : IllegalArgumentException("Tema kartu tidak valid: $theme")

class MissingCardPocketException : IllegalArgumentException("Dompet terhubung wajib dipilih")

/**
 * Aturan validasi murni untuk pembuatan kartu tampilan (tanpa dependensi Android/Firebase).
 * Diuji penuh di `CardRulesTest`.
 */
object CardRules {
    fun validateHolderName(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) throw EmptyCardHolderNameException()
        if (trimmed.length > CardItem.MAX_HOLDER_NAME_LENGTH) throw CardHolderNameTooLongException()
        return trimmed
    }

    fun validateLast4(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.length != CardItem.LAST4_LENGTH || trimmed.any { it !in '0'..'9' }) {
            throw InvalidCardLast4Exception()
        }
        return trimmed
    }

    fun validateTheme(theme: String): String {
        val normalized = theme.trim().lowercase()
        if (normalized !in CardItem.VALID_THEMES) {
            throw InvalidCardThemeException(theme)
        }
        return normalized
    }

    fun validatePocketId(pocketId: String?): String {
        val trimmed = pocketId?.trim().orEmpty()
        if (trimmed.isEmpty()) throw MissingCardPocketException()
        return trimmed
    }

    fun normalizeThemeOrDefault(theme: String?): String =
        theme?.trim()?.lowercase()?.takeIf { it in CardItem.VALID_THEMES } ?: CardItem.THEME_CREAM
}

/**
 * Repository Firestore untuk koleksi `users/{uid}/cards/{cardId}` (ARSITEKTUR.md bagian 3.4).
 * Listener otomatis mengikuti perubahan sesi FirebaseAuth agar tidak pernah membocorkan data akun lama.
 */
@Singleton
class CardRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) {
    private fun requireUid(): String =
        firebaseAuth.currentUser?.uid ?: throw IllegalStateException("Sesi pengguna belum aktif")

    private fun cardsCollection(uid: String) =
        firestore.collection(UserRepository.COLLECTION_USERS)
            .document(uid)
            .collection(COLLECTION_CARDS)

    /**
     * Mengamati seluruh kartu tampilan pengguna secara real-time berurut terbaru terlebih dahulu.
     */
    fun observeAll(): Flow<List<CardItem>> = callbackFlow {
        val lock = Any()
        var snapshotRegistration: ListenerRegistration? = null
        var activeUid: String? = null
        var hasAttached = false

        fun attachForUser(uid: String?) = synchronized(lock) {
            if (hasAttached && uid == activeUid && (uid == null || snapshotRegistration != null)) return@synchronized
            hasAttached = true
            snapshotRegistration?.remove()
            snapshotRegistration = null
            activeUid = uid

            if (uid == null) {
                trySend(emptyList())
                return@synchronized
            }

            snapshotRegistration = cardsCollection(uid)
                .addSnapshotListener { snapshot, error ->
                    // Abaikan event/snapshot/PERMISSION_DENIED dari listener lama saat pengguna keluar / ganti akun.
                    if (firebaseAuth.currentUser?.uid != uid || synchronized(lock) { activeUid != uid }) {
                        return@addSnapshotListener
                    }
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val items = snapshot?.documents
                        ?.mapNotNull { doc -> doc.toObject(CardItem::class.java) }
                        ?.sortedWith(
                            compareByDescending<CardItem> { it.createdAt.seconds }
                                .thenByDescending { it.createdAt.nanoseconds },
                        )
                        ?: emptyList()
                    trySend(items)
                }
        }

        val authListener = FirebaseAuth.AuthStateListener { auth ->
            attachForUser(auth.currentUser?.uid)
        }
        firebaseAuth.addAuthStateListener(authListener)
        attachForUser(firebaseAuth.currentUser?.uid)

        awaitClose {
            firebaseAuth.removeAuthStateListener(authListener)
            synchronized(lock) {
                snapshotRegistration?.remove()
                snapshotRegistration = null
                activeUid = null
            }
        }
    }

    suspend fun create(
        holderName: String,
        pocketId: String?,
        last4: String?,
        theme: String,
    ): CardItem {
        val cleanName = CardRules.validateHolderName(holderName)
        val cleanPocketId = CardRules.validatePocketId(pocketId)
        val cleanLast4 = CardRules.validateLast4(last4)
        val cleanTheme = CardRules.validateTheme(theme)
        val uid = requireUid()

        val docRef = cardsCollection(uid).document()
        val item = CardItem(
            id = docRef.id,
            holderName = cleanName,
            pocketId = cleanPocketId,
            last4 = cleanLast4,
            theme = cleanTheme,
            createdAt = Timestamp.now(),
        )
        docRef.set(item).await()
        return item
    }

    suspend fun delete(cardId: String) {
        val uid = requireUid()
        require(cardId.isNotBlank()) { "ID kartu tidak valid" }
        cardsCollection(uid).document(cardId).delete().await()
    }

    companion object {
        const val COLLECTION_CARDS = "cards"
    }
}

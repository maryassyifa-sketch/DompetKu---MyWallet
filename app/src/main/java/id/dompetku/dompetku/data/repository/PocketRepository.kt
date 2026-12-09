package id.dompetku.dompetku.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import id.dompetku.dompetku.data.model.Pocket
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository Firestore untuk koleksi `users/{uid}/pockets/{pocketId}` (ARSITEKTUR.md bagian 3.2 & 7).
 * Listener Firestore otomatis mengikuti perubahan sesi FirebaseAuth sehingga tidak pernah menampilkan
 * data pengguna sebelumnya setelah keluar/ganti akun.
 */
@Singleton
class PocketRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) {
    private fun requireUid(): String =
        firebaseAuth.currentUser?.uid ?: throw IllegalStateException("Sesi pengguna belum aktif")

    private fun pocketsCollection(uid: String) =
        firestore.collection(UserRepository.COLLECTION_USERS)
            .document(uid)
            .collection(UserRepository.COLLECTION_POCKETS)

    /**
     * Mengamati seluruh dompet pengguna (aktif maupun diarsipkan) secara real-time.
     * Diurutkan: Dompet Utama (`primary = true`) selalu pertama, lalu urutan waktu pembuatan.
     */
    fun observeAllRaw(): Flow<List<Pocket>> = callbackFlow {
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

            snapshotRegistration = pocketsCollection(uid)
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
                        ?.mapNotNull { doc -> doc.toObject(Pocket::class.java) }
                        ?.sortedWith(
                            compareByDescending<Pocket> { it.primary }
                                .thenBy { it.createdAt.seconds }
                                .thenBy { it.createdAt.nanoseconds },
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

    /**
     * Mengamati hanya dompet aktif (`archived == false`) untuk layar Dompet & Aset Saya.
     */
    fun observeAll(): Flow<List<Pocket>> = observeAllRaw().map { all ->
        all.filter { !it.archived }
    }

    fun observeById(pocketId: String): Flow<Pocket?> = observeAllRaw().map { all ->
        all.firstOrNull { it.id == pocketId }
    }

    suspend fun create(pocket: Pocket): String {
        val uid = requireUid()
        val trimmedName = pocket.name.trim()
        require(trimmedName.isNotEmpty()) { "Nama dompet wajib diisi" }
        require(pocket.balance >= 0L) { "Saldo awal tidak boleh negatif" }

        val now = Timestamp.now()
        val docRef = pocketsCollection(uid).document()
        val toSave = pocket.copy(
            id = docRef.id,
            name = trimmedName,
            accountLabel = pocket.accountLabel?.trim()?.takeIf { it.isNotEmpty() },
            primary = false,
            archived = false,
            syncMode = Pocket.SYNC_MODE_MANUAL,
            createdAt = now,
            updatedAt = now,
        )
        docRef.set(toSave).await()
        return docRef.id
    }

    suspend fun update(
        pocketId: String,
        name: String,
        iconKey: String,
        accountLabel: String?,
    ) {
        val uid = requireUid()
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Nama dompet wajib diisi" }

        val docRef = pocketsCollection(uid).document(pocketId)
        val snapshot = docRef.get().await()
        if (!snapshot.exists()) {
            throw IllegalStateException("Dompet tidak ditemukan")
        }

        docRef.update(
            mapOf(
                "name" to trimmedName,
                "iconKey" to iconKey,
                "accountLabel" to accountLabel?.trim()?.takeIf { it.isNotEmpty() },
                "updatedAt" to Timestamp.now(),
            ),
        ).await()
    }

    suspend fun setArchived(pocketId: String, archived: Boolean) {
        val uid = requireUid()
        val docRef = pocketsCollection(uid).document(pocketId)
        val snapshot = docRef.get().await()
        val existing = snapshot.toObject(Pocket::class.java)
            ?: throw IllegalStateException("Dompet tidak ditemukan")

        if (archived && existing.primary) {
            throw IllegalStateException("Dompet Utama tidak dapat diarsipkan")
        }

        docRef.update(
            mapOf(
                "archived" to archived,
                "updatedAt" to Timestamp.now(),
            ),
        ).await()
    }
}

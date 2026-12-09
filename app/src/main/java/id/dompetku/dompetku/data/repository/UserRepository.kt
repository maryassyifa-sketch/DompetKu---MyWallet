package id.dompetku.dompetku.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import id.dompetku.dompetku.data.model.AppUser
import id.dompetku.dompetku.data.model.Pocket
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mengelola dokumen profil pengguna `users/{uid}` dan inisialisasi "Dompet Utama" sekali saja
 * dalam satu operasi WriteBatch (ARSITEKTUR.md bagian 7 - F01).
 */
@Singleton
class UserRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) {
    /**
     * Mengamati profil pengguna aktif (`users/{uid}`) secara real-time mengikuti sesi FirebaseAuth.
     */
    fun observeCurrentUser(): Flow<AppUser?> = callbackFlow {
        val lock = Any()
        var snapshotRegistration: ListenerRegistration? = null
        var activeUid: String? = null
        var hasAttached = false

        fun attachForUser(firebaseUser: FirebaseUser?) = synchronized(lock) {
            val uid = firebaseUser?.uid
            if (hasAttached && uid == activeUid && (uid == null || snapshotRegistration != null)) return@synchronized
            hasAttached = true
            snapshotRegistration?.remove()
            snapshotRegistration = null
            activeUid = uid

            if (uid == null) {
                trySend(null)
                return@synchronized
            }

            snapshotRegistration = firestore.collection(COLLECTION_USERS)
                .document(uid)
                .addSnapshotListener { snapshot, error ->
                    // Abaikan event/snapshot/PERMISSION_DENIED dari listener lama saat pengguna baru keluar / berganti sesi.
                    if (firebaseAuth.currentUser?.uid != uid || synchronized(lock) { activeUid != uid }) {
                        return@addSnapshotListener
                    }
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val docUser = snapshot?.toObject(AppUser::class.java)
                    if (docUser != null) {
                        trySend(docUser)
                    } else {
                        trySend(
                            AppUser(
                                displayName = firebaseUser.displayName
                                    ?.takeIf { it.isNotBlank() }
                                    ?: firebaseUser.email?.substringBefore("@").orEmpty(),
                                phone = firebaseUser.phoneNumber,
                                email = firebaseUser.email,
                                photoUrl = firebaseUser.photoUrl?.toString(),
                            ),
                        )
                    }
                }
        }

        val authListener = FirebaseAuth.AuthStateListener { auth ->
            attachForUser(auth.currentUser)
        }
        firebaseAuth.addAuthStateListener(authListener)
        attachForUser(firebaseAuth.currentUser)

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
     * Memastikan dokumen `users/{uid}` dan dompet `Dompet Utama` terbentuk tepat satu kali.
     * Jika dokumen pengguna sudah ada, fungsi ini tidak menimpa nama atau saldo dompet yang ada.
     *
     * @return true jika dokumen baru dibuat, false jika sudah ada sebelumnya.
     */
    suspend fun ensureUserDocument(
        firebaseUser: FirebaseUser,
        authMethod: String,
        defaultDisplayName: String,
        mainPocketName: String,
    ): Boolean {
        return ensureUserDocument(
            uid = firebaseUser.uid,
            displayName = firebaseUser.displayName
                ?.takeIf { it.isNotBlank() }
                ?: firebaseUser.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: defaultDisplayName,
            phone = firebaseUser.phoneNumber?.takeIf { it.isNotBlank() },
            email = firebaseUser.email?.takeIf { it.isNotBlank() },
            photoUrl = firebaseUser.photoUrl?.toString()?.takeIf { it.isNotBlank() },
            authMethod = authMethod,
            mainPocketName = mainPocketName,
        )
    }

    suspend fun ensureUserDocument(
        uid: String,
        displayName: String,
        phone: String?,
        email: String?,
        photoUrl: String?,
        authMethod: String,
        mainPocketName: String,
    ): Boolean {
        val userRef = firestore.collection(COLLECTION_USERS).document(uid)
        val userSnapshot = userRef.get().await()
        if (userSnapshot.exists()) {
            return false
        }

        val now = Timestamp.now()
        val mainPocketRef = userRef
            .collection(COLLECTION_POCKETS)
            .document(Pocket.MAIN_POCKET_ID)

        val newUser = AppUser(
            displayName = displayName,
            phone = phone,
            email = email,
            photoUrl = photoUrl,
            authMethod = authMethod,
            currency = AppUser.CURRENCY_IDR,
            createdAt = now,
            updatedAt = now,
        )

        val mainPocket = Pocket(
            id = Pocket.MAIN_POCKET_ID,
            name = mainPocketName,
            type = Pocket.TYPE_MAIN,
            providerId = null,
            accountLabel = null,
            balance = 0L,
            syncMode = Pocket.SYNC_MODE_MANUAL,
            iconKey = Pocket.ICON_KEY_MAIN,
            primary = true,
            archived = false,
            createdAt = now,
            updatedAt = now,
        )

        val batch = firestore.batch()
        batch.set(userRef, newUser)
        batch.set(mainPocketRef, mainPocket)
        batch.commit().await()
        return true
    }

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_POCKETS = "pockets"
    }
}

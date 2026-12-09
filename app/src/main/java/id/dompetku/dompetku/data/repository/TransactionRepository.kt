package id.dompetku.dompetku.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

class InvalidTransactionAmountException : IllegalArgumentException("Nominal transaksi harus lebih dari Rp0")

class InsufficientBalanceException(
    val pocketName: String,
    val availableBalance: Long,
    val requestedAmount: Long,
) : IllegalStateException("Saldo $pocketName tidak cukup (tersedia $availableBalance, butuh $requestedAmount)")

class SamePocketTransferException : IllegalArgumentException("Dompet asal dan tujuan tidak boleh sama")

class InvalidTransactionNoteException : IllegalArgumentException("Catatan melebihi batas 100 karakter")

class PocketNotFoundException(val pocketId: String) : IllegalStateException("Dompet $pocketId tidak ditemukan")

class ArchivedPocketException(val pocketName: String) : IllegalStateException("Dompet $pocketName sudah diarsipkan")

data class TransferBalancesResult(
    val newFromBalance: Long,
    val newToBalance: Long,
)

data class TransactionReceipt(
    val transactionId: String,
    val type: String,
    val amount: Long,
    val pocketId: String,
    val pocketName: String,
    val balanceAfter: Long,
    val toPocketId: String? = null,
    val toPocketName: String? = null,
    val toBalanceAfter: Long? = null,
    val categoryKey: String? = null,
    val note: String? = null,
    val occurredAt: Timestamp = Timestamp.now(),
)

/**
 * Aturan bisnis murni (tanpa dependensi Android/Firebase) untuk perhitungan dan validasi saldo.
 * Diuji penuh di `TransactionRulesTest`.
 */
object TransactionRules {
    fun computeIncomeBalance(currentBalance: Long, amount: Long): Long {
        if (amount <= 0L) throw InvalidTransactionAmountException()
        if (currentBalance < 0L) throw IllegalStateException("Saldo saat ini tidak valid")
        return try {
            Math.addExact(currentBalance, amount)
        } catch (_: ArithmeticException) {
            throw InvalidTransactionAmountException()
        }
    }

    fun computeExpenseBalance(
        currentBalance: Long,
        amount: Long,
        pocketName: String = "",
    ): Long {
        if (amount <= 0L) throw InvalidTransactionAmountException()
        if (currentBalance < amount) {
            throw InsufficientBalanceException(
                pocketName = pocketName,
                availableBalance = currentBalance,
                requestedAmount = amount,
            )
        }
        return currentBalance - amount
    }

    fun computeTransferBalances(
        fromPocketId: String,
        toPocketId: String,
        fromBalance: Long,
        toBalance: Long,
        amount: Long,
        fromPocketName: String = "",
    ): TransferBalancesResult {
        if (fromPocketId.isBlank() || toPocketId.isBlank() || fromPocketId == toPocketId) {
            throw SamePocketTransferException()
        }
        val nextFrom = computeExpenseBalance(
            currentBalance = fromBalance,
            amount = amount,
            pocketName = fromPocketName,
        )
        val nextTo = computeIncomeBalance(
            currentBalance = toBalance,
            amount = amount,
        )
        return TransferBalancesResult(
            newFromBalance = nextFrom,
            newToBalance = nextTo,
        )
    }

    fun sanitizeAndValidateNote(note: String?): String? {
        val trimmed = note?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.length > TransactionEntry.MAX_NOTE_LENGTH) {
            throw InvalidTransactionNoteException()
        }
        return trimmed
    }
}

/**
 * Repository Firestore untuk koleksi `users/{uid}/transactions/{txId}`.
 * Konsistensi transaksi dan saldo dijaga melalui satu `db.runTransaction` atomik (ARSITEKTUR.md §7).
 */
@Singleton
class TransactionRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) {
    private fun requireUid(): String =
        firebaseAuth.currentUser?.uid ?: throw IllegalStateException("Sesi pengguna belum aktif")

    private fun userDoc(uid: String) =
        firestore.collection(UserRepository.COLLECTION_USERS).document(uid)

    private fun transactionsCollection(uid: String) =
        userDoc(uid).collection(COLLECTION_TRANSACTIONS)

    private fun pocketsCollection(uid: String) =
        userDoc(uid).collection(UserRepository.COLLECTION_POCKETS)

    /**
     * Mengamati seluruh transaksi pengguna secara real-time berurut `occurredAt DESC`
     * (indeks tunggal otomatis Firestore). Listener otomatis mengikuti perubahan sesi Auth.
     */
    fun observeAll(): Flow<List<TransactionEntry>> = callbackFlow {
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

            snapshotRegistration = transactionsCollection(uid)
                .orderBy(FIELD_OCCURRED_AT, Query.Direction.DESCENDING)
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
                        ?.mapNotNull { doc -> doc.toObject(TransactionEntry::class.java) }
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
     * Menyaring transaksi yang melibatkan dompet tertentu baik sebagai sumber (`pocketId`)
     * maupun tujuan transfer (`toPocketId`), lihat KEPUTUSAN.md D13.
     */
    fun observeByPocket(pocketId: String): Flow<List<TransactionEntry>> = observeAll().map { all ->
        all.filter { tx -> tx.pocketId == pocketId || tx.toPocketId == pocketId }
    }

    /**
     * F06: Mencatat pemasukan atau pengeluaran sekaligus memperbarui saldo dompet dalam satu
     * `db.runTransaction` atomik. Pengeluaran yang membuat saldo negatif ditolak.
     */
    suspend fun addIncomeOrExpense(
        type: String,
        amount: Long,
        pocketId: String,
        categoryKey: String,
        note: String?,
        occurredAt: Timestamp = Timestamp.now(),
    ): TransactionReceipt {
        require(type == TransactionEntry.TYPE_INCOME || type == TransactionEntry.TYPE_EXPENSE) {
            "Tipe harus income atau expense"
        }
        if (amount <= 0L) throw InvalidTransactionAmountException()
        val cleanNote = TransactionRules.sanitizeAndValidateNote(note)
        val uid = requireUid()

        val pocketRef = pocketsCollection(uid).document(pocketId)
        val txRef = transactionsCollection(uid).document()
        val now = Timestamp.now()

        return firestore.runTransaction { tx ->
            // 1. READ sebelum WRITE
            val pocketSnap = tx.get(pocketRef)
            val pocket = pocketSnap.toObject(Pocket::class.java)
                ?: throw PocketNotFoundException(pocketId)
            if (pocket.archived) {
                throw ArchivedPocketException(pocket.name)
            }

            // 2. VALIDASI & HITUNG SALDO BARU
            val newBalance = if (type == TransactionEntry.TYPE_INCOME) {
                TransactionRules.computeIncomeBalance(pocket.balance, amount)
            } else {
                TransactionRules.computeExpenseBalance(pocket.balance, amount, pocket.name)
            }

            val entry = TransactionEntry(
                id = txRef.id,
                type = type,
                amount = amount,
                pocketId = pocketId,
                toPocketId = null,
                categoryKey = categoryKey,
                note = cleanNote,
                occurredAt = occurredAt,
                createdAt = now,
            )

            // 3. WRITE atomik (dokumen transaksi + saldo dompet)
            tx.set(txRef, entry)
            tx.update(
                pocketRef,
                mapOf(
                    "balance" to newBalance,
                    "updatedAt" to now,
                ),
            )

            TransactionReceipt(
                transactionId = txRef.id,
                type = type,
                amount = amount,
                pocketId = pocketId,
                pocketName = pocket.name,
                balanceAfter = newBalance,
                categoryKey = categoryKey,
                note = cleanNote,
                occurredAt = occurredAt,
            )
        }.await()
    }

    /**
     * F07: Transfer antar dompet dalam satu `db.runTransaction` atomik.
     * Mematuhi aturan Firestore: SEMUA operasi baca (`tx.get`) selesai sebelum operasi tulis pertama.
     */
    suspend fun transfer(
        fromPocketId: String,
        toPocketId: String,
        amount: Long,
        note: String?,
        occurredAt: Timestamp = Timestamp.now(),
    ): TransactionReceipt {
        if (fromPocketId.isBlank() || toPocketId.isBlank() || fromPocketId == toPocketId) {
            throw SamePocketTransferException()
        }
        if (amount <= 0L) throw InvalidTransactionAmountException()
        val cleanNote = TransactionRules.sanitizeAndValidateNote(note)
        val uid = requireUid()

        val fromRef = pocketsCollection(uid).document(fromPocketId)
        val toRef = pocketsCollection(uid).document(toPocketId)
        val txRef = transactionsCollection(uid).document()
        val now = Timestamp.now()

        return firestore.runTransaction { tx ->
            // 1. SEMUA READ sebelum WRITE (aturan wajib Firestore Transaction)
            val fromSnap = tx.get(fromRef)
            val toSnap = tx.get(toRef)

            val fromPocket = fromSnap.toObject(Pocket::class.java)
                ?: throw PocketNotFoundException(fromPocketId)
            val toPocket = toSnap.toObject(Pocket::class.java)
                ?: throw PocketNotFoundException(toPocketId)

            if (fromPocket.archived) throw ArchivedPocketException(fromPocket.name)
            if (toPocket.archived) throw ArchivedPocketException(toPocket.name)

            // 2. VALIDASI & HITUNG SALDO KEDUA DOMPET
            val balances = TransactionRules.computeTransferBalances(
                fromPocketId = fromPocketId,
                toPocketId = toPocketId,
                fromBalance = fromPocket.balance,
                toBalance = toPocket.balance,
                amount = amount,
                fromPocketName = fromPocket.name,
            )

            val entry = TransactionEntry(
                id = txRef.id,
                type = TransactionEntry.TYPE_TRANSFER,
                amount = amount,
                pocketId = fromPocketId,
                toPocketId = toPocketId,
                categoryKey = null,
                note = cleanNote,
                occurredAt = occurredAt,
                createdAt = now,
            )

            // 3. SEMUA WRITE atomik (1 transaksi + 2 pembaruan saldo)
            tx.set(txRef, entry)
            tx.update(
                fromRef,
                mapOf(
                    "balance" to balances.newFromBalance,
                    "updatedAt" to now,
                ),
            )
            tx.update(
                toRef,
                mapOf(
                    "balance" to balances.newToBalance,
                    "updatedAt" to now,
                ),
            )

            TransactionReceipt(
                transactionId = txRef.id,
                type = TransactionEntry.TYPE_TRANSFER,
                amount = amount,
                pocketId = fromPocketId,
                pocketName = fromPocket.name,
                balanceAfter = balances.newFromBalance,
                toPocketId = toPocketId,
                toPocketName = toPocket.name,
                toBalanceAfter = balances.newToBalance,
                categoryKey = null,
                note = cleanNote,
                occurredAt = occurredAt,
            )
        }.await()
    }

    companion object {
        const val COLLECTION_TRANSACTIONS = "transactions"
        const val FIELD_OCCURRED_AT = "occurredAt"
    }
}

package id.dompetku.dompetku.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

/**
 * Model dokumen `users/{uid}/transactions/{txId}` (ARSITEKTUR.md bagian 3.3).
 * Nominal selalu disimpan sebagai `Long` Rupiah (> 0) tanpa desimal.
 */
data class TransactionEntry(
    @DocumentId val id: String = "",
    val type: String = TYPE_EXPENSE,
    val amount: Long = 0L,
    val pocketId: String = "",
    val toPocketId: String? = null,
    val categoryKey: String? = null,
    val note: String? = null,
    val occurredAt: Timestamp = Timestamp.now(),
    val createdAt: Timestamp = Timestamp.now(),
) {
    companion object {
        const val TYPE_INCOME = "income"
        const val TYPE_EXPENSE = "expense"
        const val TYPE_TRANSFER = "transfer"
        const val MAX_NOTE_LENGTH = 100
    }
}

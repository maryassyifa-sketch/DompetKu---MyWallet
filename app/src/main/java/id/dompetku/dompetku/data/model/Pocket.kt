package id.dompetku.dompetku.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

/**
 * Model dokumen users/{uid}/pockets/{pocketId} (ARSITEKTUR.md bagian 3.2).
 * Seluruh field boolean tidak memakai awalan `is` agar nama field Firestore cocok 100%.
 */
data class Pocket(
    @DocumentId val id: String = "",
    val name: String = "",
    val type: String = TYPE_PROVIDER,
    val providerId: String? = null,
    val accountLabel: String? = null,
    val balance: Long = 0L,
    val syncMode: String = SYNC_MODE_MANUAL,
    val iconKey: String = "",
    val primary: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Timestamp = Timestamp.now(),
    val updatedAt: Timestamp = Timestamp.now(),
) {
    companion object {
        const val MAIN_POCKET_ID = "main"
        const val TYPE_MAIN = "main"
        const val TYPE_PROVIDER = "provider"
        const val TYPE_SAVINGS = "savings"
        const val TYPE_CASH = "cash"
        const val SYNC_MODE_MANUAL = "manual"
        const val SYNC_MODE_API = "api"
        const val ICON_KEY_MAIN = "ic_pocket_main"
    }
}

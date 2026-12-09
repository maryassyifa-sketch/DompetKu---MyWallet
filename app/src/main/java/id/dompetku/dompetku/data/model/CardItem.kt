package id.dompetku.dompetku.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

/**
 * Model dokumen `users/{uid}/cards/{cardId}` (ARSITEKTUR.md bagian 3.4).
 * Kartu di MVP adalah kartu tampilan (visual) yang terhubung ke satu dompet.
 * Bukan kartu debit sungguhan dan tidak menyimpan nomor kartu lengkap.
 */
data class CardItem(
    @DocumentId val id: String = "",
    val holderName: String = "",
    val pocketId: String = "",
    val last4: String? = null,
    val theme: String = THEME_CREAM,
    val createdAt: Timestamp = Timestamp.now(),
) {
    companion object {
        const val THEME_CREAM = "cream"
        const val THEME_YELLOW = "yellow"
        const val THEME_DARK = "dark"
        const val MAX_HOLDER_NAME_LENGTH = 40
        const val LAST4_LENGTH = 4

        val VALID_THEMES: Set<String> = setOf(
            THEME_CREAM,
            THEME_YELLOW,
            THEME_DARK,
        )
    }
}

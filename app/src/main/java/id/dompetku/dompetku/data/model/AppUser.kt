package id.dompetku.dompetku.data.model

import com.google.firebase.Timestamp

/**
 * Model dokumen users/{uid} (ARSITEKTUR.md bagian 3.1).
 * Semua properti memiliki nilai default agar kompatibel dengan deserialisasi Firestore.
 */
data class AppUser(
    val displayName: String = "",
    val phone: String? = null,
    val email: String? = null,
    val photoUrl: String? = null,
    val authMethod: String = AUTH_METHOD_PHONE,
    val currency: String = CURRENCY_IDR,
    val createdAt: Timestamp = Timestamp.now(),
    val updatedAt: Timestamp = Timestamp.now(),
) {
    companion object {
        const val AUTH_METHOD_PHONE = "phone"
        const val AUTH_METHOD_GOOGLE = "google"
        const val CURRENCY_IDR = "IDR"
    }
}

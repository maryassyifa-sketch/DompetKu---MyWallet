package id.dompetku.dompetku.data.model

import androidx.annotation.DrawableRes

/**
 * Metadata statis penyedia e-wallet / bank (ARSITEKTUR.md bagian 3.6).
 * Logo memakai lingkaran berwarna dengan inisial buatan sendiri agar tidak menyalin merek lain.
 */
data class ProviderInfo(
    val id: String,
    val name: String,
    val kind: String,
    val initials: String,
    val colorHex: Long,
    val darkText: Boolean = false,
    @param:DrawableRes val logoRes: Int = 0,
) {
    val isEwallet: Boolean
        get() = kind == KIND_EWALLET

    val isBank: Boolean
        get() = kind == KIND_BANK

    companion object {
        const val KIND_EWALLET = "ewallet"
        const val KIND_BANK = "bank"
    }
}

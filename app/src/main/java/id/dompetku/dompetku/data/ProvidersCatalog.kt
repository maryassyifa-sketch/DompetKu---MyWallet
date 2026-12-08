package id.dompetku.dompetku.data

import id.dompetku.dompetku.data.model.ProviderInfo

/**
 * Daftar statis seluruh provider e-wallet & bank di MVP (ARSITEKTUR.md bagian 3.6).
 */
object ProvidersCatalog {
    const val ID_GOPAY = "gopay"

    val all: List<ProviderInfo> = listOf(
        // E-Wallet
        ProviderInfo(
            id = "gopay",
            name = "GoPay",
            kind = ProviderInfo.KIND_EWALLET,
            initials = "GP",
            colorHex = 0xFF01AED5,
        ),
        ProviderInfo(
            id = "dana",
            name = "DANA",
            kind = ProviderInfo.KIND_EWALLET,
            initials = "DN",
            colorHex = 0xFF118EEA,
        ),
        ProviderInfo(
            id = "ovo",
            name = "OVO",
            kind = ProviderInfo.KIND_EWALLET,
            initials = "OV",
            colorHex = 0xFF4C3494,
        ),
        ProviderInfo(
            id = "shopeepay",
            name = "ShopeePay",
            kind = ProviderInfo.KIND_EWALLET,
            initials = "SP",
            colorHex = 0xFFEE4D2D,
        ),
        ProviderInfo(
            id = "linkaja",
            name = "LinkAja",
            kind = ProviderInfo.KIND_EWALLET,
            initials = "LA",
            colorHex = 0xFFE82529,
        ),
        // Bank
        ProviderInfo(
            id = "jago",
            name = "Bank Jago",
            kind = ProviderInfo.KIND_BANK,
            initials = "JG",
            colorHex = 0xFFFDAE27,
            darkText = true,
        ),
        ProviderInfo(
            id = "bca",
            name = "BCA",
            kind = ProviderInfo.KIND_BANK,
            initials = "BC",
            colorHex = 0xFF00529C,
        ),
        ProviderInfo(
            id = "bri",
            name = "BRI",
            kind = ProviderInfo.KIND_BANK,
            initials = "BR",
            colorHex = 0xFF00529B,
        ),
        ProviderInfo(
            id = "bni",
            name = "BNI",
            kind = ProviderInfo.KIND_BANK,
            initials = "BN",
            colorHex = 0xFFF15A22,
        ),
        ProviderInfo(
            id = "mandiri",
            name = "Mandiri",
            kind = ProviderInfo.KIND_BANK,
            initials = "MD",
            colorHex = 0xFF003D79,
        ),
        ProviderInfo(
            id = "bsi",
            name = "BSI",
            kind = ProviderInfo.KIND_BANK,
            initials = "BS",
            colorHex = 0xFF00A39D,
        ),
        ProviderInfo(
            id = "seabank",
            name = "SeaBank",
            kind = ProviderInfo.KIND_BANK,
            initials = "SB",
            colorHex = 0xFFFF6B00,
        ),
        ProviderInfo(
            id = "blu",
            name = "blu",
            kind = ProviderInfo.KIND_BANK,
            initials = "BL",
            colorHex = 0xFF00B4CC,
        ),
    )

    private val byIdMap: Map<String, ProviderInfo> = all.associateBy { it.id }

    fun findById(id: String?): ProviderInfo? = id?.let { byIdMap[it] }

    fun byKind(kind: String?): List<ProviderInfo> =
        if (kind == null) all else all.filter { it.kind == kind }
}

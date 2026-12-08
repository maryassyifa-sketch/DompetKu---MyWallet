package id.dompetku.dompetku.core.navigation

/**
 * Konstanta seluruh route Dompetku (docs/ARSITEKTUR.md bagian 4).
 */
object Routes {
    const val LOGIN = "login"
    const val LOGIN_OTP = "login/otp"
    const val PIN_CREATE = "pin/create"
    const val PIN_ENTER = "pin/enter"

    const val HOME = "home"
    const val POCKETS = "pockets"
    const val POCKETS_NEW = "pockets/new"
    const val POCKETS_FORM = "pockets/form/{type}"
    const val POCKETS_EDIT = "pockets/edit/{id}"
    const val POCKETS_LINK = "pockets/link"
    const val POCKETS_LINK_FORM = "pockets/link/{providerId}"
    const val POCKET_DETAIL = "pockets/{id}"

    const val TRANSACTIONS = "transactions"
    const val TRANSACTIONS_ADD = "transactions/add/{type}?pocketId={pocketId}"
    const val TRANSACTIONS_TRANSFER = "transactions/transfer?fromPocketId={fromPocketId}"
    const val TRANSACTIONS_HISTORY = "transactions/history?pocketId={pocketId}"

    const val CARDS = "cards"
    const val CARDS_ADD = "cards/add"

    const val REPORTS = "reports"

    const val PROFILE = "profile"
    const val PROFILE_EDIT = "profile/edit"
    const val PROFILE_PIN = "profile/pin"

    val bottomTabRoutes: Set<String> = setOf(
        HOME,
        POCKETS,
        TRANSACTIONS,
        CARDS,
        PROFILE,
    )

    fun pocketDetail(pocketId: String): String = "pockets/$pocketId"

    fun pocketForm(type: String): String = "pockets/form/$type"

    fun pocketEdit(pocketId: String): String = "pockets/edit/$pocketId"

    fun pocketLinkForm(providerId: String): String = "pockets/link/$providerId"

    fun addTransaction(type: String, pocketId: String? = null): String {
        return if (pocketId.isNullOrBlank()) {
            "transactions/add/$type"
        } else {
            "transactions/add/$type?pocketId=$pocketId"
        }
    }

    fun transfer(fromPocketId: String? = null): String {
        return if (fromPocketId.isNullOrBlank()) {
            "transactions/transfer"
        } else {
            "transactions/transfer?fromPocketId=$fromPocketId"
        }
    }

    fun transactionHistory(pocketId: String? = null): String {
        return if (pocketId.isNullOrBlank()) {
            "transactions/history"
        } else {
            "transactions/history?pocketId=$pocketId"
        }
    }
}

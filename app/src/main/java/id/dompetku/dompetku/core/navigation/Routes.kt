package id.dompetku.dompetku.core.navigation

/**
 * Konstanta seluruh route Dompetku (ARSITEKTUR.md bagian 4).
 */
object Routes {
    const val LOGIN = "login"
    const val LOGIN_OTP = "login/otp"
    const val PIN_CREATE = "pin/create"
    const val PIN_ENTER = "pin/enter"

    const val HOME = "home"
    const val POCKETS = "pockets"
    const val POCKETS_NEW = "pockets/new"
    const val POCKETS_LINK = "pockets/link"
    const val POCKET_DETAIL = "pockets/{id}"

    const val TRANSACTIONS = "transactions"
    const val TRANSACTIONS_ADD = "transactions/add/{type}"
    const val TRANSACTIONS_TRANSFER = "transactions/transfer"
    const val TRANSACTIONS_HISTORY = "transactions/history"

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
}

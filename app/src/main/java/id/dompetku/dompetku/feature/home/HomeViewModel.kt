package id.dompetku.dompetku.feature.home

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.dompetku.dompetku.R
import id.dompetku.dompetku.data.model.AppUser
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.data.repository.PocketRepository
import id.dompetku.dompetku.data.repository.TransactionRepository
import id.dompetku.dompetku.data.repository.UserRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Aturan murni perhitungan ringkasan Beranda (tanpa ketergantungan Android/Firebase)
 * untuk diuji penuh pada unit test.
 */
object HomeSummaryRules {
    const val RECENT_TRANSACTIONS_LIMIT = 5

    fun computeTotalActiveBalance(pockets: List<Pocket>): Long =
        pockets
            .asSequence()
            .filter { !it.archived }
            .sumOf { it.balance.coerceAtLeast(0L) }

    fun selectPrimaryPocket(pockets: List<Pocket>): Pocket? {
        val active = pockets.filter { !it.archived }
        return active.firstOrNull { it.primary } ?: active.firstOrNull()
    }

    fun selectRecentTransactions(
        transactions: List<TransactionEntry>,
        limit: Int = RECENT_TRANSACTIONS_LIMIT,
    ): List<TransactionEntry> {
        if (limit <= 0) return emptyList()
        return transactions
            .sortedWith(
                compareByDescending<TransactionEntry> { it.occurredAt.seconds }
                    .thenByDescending { it.occurredAt.nanoseconds },
            )
            .take(limit)
    }

    fun computeUserInitials(displayName: String?): String {
        val words = displayName
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.map { token -> token.filter { it.isLetterOrDigit() } }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        return when {
            words.isEmpty() -> "DK"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> "${words[0].first()}${words[1].first()}".uppercase()
        }
    }
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val user: AppUser? = null,
    val activePockets: List<Pocket> = emptyList(),
    val allPocketsMap: Map<String, Pocket> = emptyMap(),
    val recentTransactions: List<TransactionEntry> = emptyList(),
    val hideBalance: Boolean = false,
    @param:StringRes val loadErrorRes: Int? = null,
) {
    val totalBalance: Long
        get() = HomeSummaryRules.computeTotalActiveBalance(activePockets)

    val primaryPocket: Pocket?
        get() = HomeSummaryRules.selectPrimaryPocket(activePockets)

    val userInitials: String
        get() = HomeSummaryRules.computeUserInitials(user?.displayName)

    val pocketNamesMap: Map<String, String>
        get() = allPocketsMap.mapValues { it.value.name }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val pocketRepository: PocketRepository,
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        startObserving()
    }

    fun startObserving() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadErrorRes = null) }
        observeJob = viewModelScope.launch {
            combine(
                userRepository.observeCurrentUser(),
                pocketRepository.observeAllRaw(),
                transactionRepository.observeAll(),
            ) { user, allPockets, transactions ->
                Triple(user, allPockets, transactions)
            }
                .catch {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadErrorRes = R.string.home_error_load,
                        )
                    }
                }
                .collect { (user, allPockets, transactions) ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            user = user,
                            activePockets = allPockets.filter { p -> !p.archived },
                            allPocketsMap = allPockets.associateBy { p -> p.id },
                            recentTransactions = HomeSummaryRules.selectRecentTransactions(transactions),
                            loadErrorRes = null,
                        )
                    }
                }
        }
    }

    fun toggleHideBalance() {
        _uiState.update { it.copy(hideBalance = !it.hideBalance) }
    }

    fun setHideBalance(hidden: Boolean) {
        _uiState.update { it.copy(hideBalance = hidden) }
    }
}

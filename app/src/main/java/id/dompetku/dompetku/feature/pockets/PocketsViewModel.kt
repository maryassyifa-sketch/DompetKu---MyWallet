package id.dompetku.dompetku.feature.pockets

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.data.ProvidersCatalog
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.ProviderInfo
import id.dompetku.dompetku.data.repository.PocketRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PocketFilter {
    ALL,
    MINE,
    PROVIDER,
}

data class PocketSavedSuccess(
    val pocketId: String,
    val title: String,
    val subtitle: String,
    val pocketName: String,
    val initialBalance: Long,
    val isEdit: Boolean = false,
)

data class ArchivedNotice(
    val pocketId: String,
    val pocketName: String,
    val eventId: Long = System.currentTimeMillis(),
)

data class PocketsUiState(
    val isLoading: Boolean = true,
    val activePockets: List<Pocket> = emptyList(),
    val archivedPockets: List<Pocket> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: PocketFilter = PocketFilter.ALL,
    val hideBalance: Boolean = false,
    @param:StringRes val errorMessageRes: Int? = null,
    val isSubmittingForm: Boolean = false,
    val formSubmitSucceeded: Boolean = false,
    @param:StringRes val formErrorRes: Int? = null,
    val formShakeTrigger: Int = 0,
    val savedSuccess: PocketSavedSuccess? = null,
    val archivedNotice: ArchivedNotice? = null,
) {
    /**
     * Total Aset Saya = jumlah saldo seluruh dompet aktif (tidak diarsipkan) sesuai ARSITEKTUR.md F04.
     */
    val totalAssets: Long
        get() = activePockets.sumOf { it.balance }

    val connectedProviderIds: Set<String>
        get() = activePockets.mapNotNull { it.providerId }.toSet()

    val filteredPockets: List<Pocket>
        get() {
            val query = searchQuery.trim().lowercase()
            return activePockets.filter { pocket ->
                val matchesTab = when (selectedFilter) {
                    PocketFilter.ALL -> true
                    PocketFilter.MINE -> pocket.type != Pocket.TYPE_PROVIDER
                    PocketFilter.PROVIDER -> pocket.type == Pocket.TYPE_PROVIDER
                }
                val providerName = ProvidersCatalog.findById(pocket.providerId)?.name.orEmpty()
                val matchesQuery = query.isEmpty() ||
                    pocket.name.lowercase().contains(query) ||
                    providerName.lowercase().contains(query) ||
                    pocket.accountLabel.orEmpty().lowercase().contains(query)
                matchesTab && matchesQuery
            }
        }

    /**
     * Menampilkan kartu saran "GoPay · Hubungkan GoPay" seperti di Dompet.jpeg
     * selama GoPay belum dihubungkan dan sesuai tab/pencarian aktif.
     */
    val suggestedUnlinkedProvider: ProviderInfo?
        get() {
            if (ProvidersCatalog.ID_GOPAY in connectedProviderIds) return null
            if (selectedFilter == PocketFilter.MINE) return null
            val gopay = ProvidersCatalog.findById(ProvidersCatalog.ID_GOPAY) ?: return null
            val query = searchQuery.trim().lowercase()
            val matchesQuery = query.isEmpty() ||
                gopay.name.lowercase().contains(query) ||
                "hubungkan".contains(query)
            return if (matchesQuery) gopay else null
        }

    fun findPocketById(pocketId: String): Pocket? =
        activePockets.firstOrNull { it.id == pocketId }
            ?: archivedPockets.firstOrNull { it.id == pocketId }
}

@HiltViewModel
class PocketsViewModel @Inject constructor(
    private val pocketRepository: PocketRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PocketsUiState())
    val uiState: StateFlow<PocketsUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        startObservingPockets()
    }

    fun startObservingPockets() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessageRes = null) }
        observeJob = viewModelScope.launch {
            pocketRepository.observeAllRaw()
                .catch {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessageRes = R.string.pockets_error_load,
                        )
                    }
                }
                .collect { all ->
                    val active = all.filter { !it.archived }
                    val archived = all.filter { it.archived }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            activePockets = active,
                            archivedPockets = archived,
                            errorMessageRes = null,
                        )
                    }
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onFilterSelected(filter: PocketFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun toggleHideBalance() {
        _uiState.update { it.copy(hideBalance = !it.hideBalance) }
    }

    fun setHideBalance(hidden: Boolean) {
        _uiState.update { it.copy(hideBalance = hidden) }
    }

    fun clearFormState() {
        _uiState.update {
            it.copy(
                isSubmittingForm = false,
                formSubmitSucceeded = false,
                formErrorRes = null,
                savedSuccess = null,
            )
        }
    }

    fun consumeArchivedNotice() {
        _uiState.update { it.copy(archivedNotice = null) }
    }

    fun createPocket(
        name: String,
        formTypeArg: String,
        iconKey: String,
        accountLabel: String,
        balanceDigits: String,
        successTitle: String,
        successSubtitle: String,
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            triggerFormError(R.string.pocket_form_error_name_empty)
            return
        }
        if (trimmed.length > MAX_POCKET_NAME_LENGTH) {
            triggerFormError(R.string.pocket_form_error_name_too_long)
            return
        }

        val initialBalance = RupiahFormat.parseToLong(balanceDigits)
        val firestoreType = when (formTypeArg) {
            FORM_TYPE_SAVINGS -> Pocket.TYPE_SAVINGS
            FORM_TYPE_CASH -> Pocket.TYPE_CASH
            else -> Pocket.TYPE_CASH // "Bayar" memakai type=cash + iconKey=ic_pocket_pay (KEPUTUSAN D14)
        }

        _uiState.update {
            it.copy(
                isSubmittingForm = true,
                formSubmitSucceeded = false,
                formErrorRes = null,
            )
        }

        viewModelScope.launch {
            try {
                val createdId = pocketRepository.create(
                    Pocket(
                        name = trimmed,
                        type = firestoreType,
                        providerId = null,
                        accountLabel = accountLabel.trim().takeIf { it.isNotEmpty() },
                        balance = initialBalance,
                        syncMode = Pocket.SYNC_MODE_MANUAL,
                        iconKey = iconKey,
                        primary = false,
                        archived = false,
                    ),
                )
                _uiState.update {
                    it.copy(
                        isSubmittingForm = false,
                        formSubmitSucceeded = true,
                        savedSuccess = PocketSavedSuccess(
                            pocketId = createdId,
                            title = successTitle,
                            subtitle = successSubtitle,
                            pocketName = trimmed,
                            initialBalance = initialBalance,
                            isEdit = false,
                        ),
                    )
                }
            } catch (_: Exception) {
                triggerFormError(R.string.pocket_form_error_save)
            }
        }
    }

    fun updatePocket(
        pocketId: String,
        name: String,
        iconKey: String,
        accountLabel: String,
        successTitle: String,
        successSubtitle: String,
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            triggerFormError(R.string.pocket_form_error_name_empty)
            return
        }
        if (trimmed.length > MAX_POCKET_NAME_LENGTH) {
            triggerFormError(R.string.pocket_form_error_name_too_long)
            return
        }

        _uiState.update {
            it.copy(
                isSubmittingForm = true,
                formSubmitSucceeded = false,
                formErrorRes = null,
            )
        }

        viewModelScope.launch {
            try {
                pocketRepository.update(
                    pocketId = pocketId,
                    name = trimmed,
                    iconKey = iconKey,
                    accountLabel = accountLabel,
                )
                val existingBalance = _uiState.value.findPocketById(pocketId)?.balance ?: 0L
                _uiState.update {
                    it.copy(
                        isSubmittingForm = false,
                        formSubmitSucceeded = true,
                        savedSuccess = PocketSavedSuccess(
                            pocketId = pocketId,
                            title = successTitle,
                            subtitle = successSubtitle,
                            pocketName = trimmed,
                            initialBalance = existingBalance,
                            isEdit = true,
                        ),
                    )
                }
            } catch (_: Exception) {
                triggerFormError(R.string.pocket_form_error_save)
            }
        }
    }

    fun linkProvider(
        provider: ProviderInfo,
        accountName: String,
        maskedLabel: String,
        balanceDigits: String,
        successTitle: String,
        successSubtitle: String,
    ) {
        val trimmed = accountName.trim()
        if (trimmed.isEmpty()) {
            triggerFormError(R.string.pocket_form_error_name_empty)
            return
        }
        if (trimmed.length > MAX_POCKET_NAME_LENGTH) {
            triggerFormError(R.string.pocket_form_error_name_too_long)
            return
        }

        val initialBalance = RupiahFormat.parseToLong(balanceDigits)

        _uiState.update {
            it.copy(
                isSubmittingForm = true,
                formSubmitSucceeded = false,
                formErrorRes = null,
            )
        }

        viewModelScope.launch {
            try {
                val createdId = pocketRepository.create(
                    Pocket(
                        name = trimmed,
                        type = Pocket.TYPE_PROVIDER,
                        providerId = provider.id,
                        accountLabel = maskedLabel.trim().takeIf { it.isNotEmpty() },
                        balance = initialBalance,
                        syncMode = Pocket.SYNC_MODE_MANUAL,
                        iconKey = "provider_${provider.id}",
                        primary = false,
                        archived = false,
                    ),
                )
                _uiState.update {
                    it.copy(
                        isSubmittingForm = false,
                        formSubmitSucceeded = true,
                        savedSuccess = PocketSavedSuccess(
                            pocketId = createdId,
                            title = successTitle,
                            subtitle = successSubtitle,
                            pocketName = trimmed,
                            initialBalance = initialBalance,
                            isEdit = false,
                        ),
                    )
                }
            } catch (_: Exception) {
                triggerFormError(R.string.pocket_form_error_save)
            }
        }
    }

    fun archivePocket(pocket: Pocket, onArchived: () -> Unit = {}) {
        if (pocket.primary) return
        viewModelScope.launch {
            runCatching {
                pocketRepository.setArchived(pocket.id, archived = true)
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        archivedNotice = ArchivedNotice(
                            pocketId = pocket.id,
                            pocketName = pocket.name,
                        ),
                    )
                }
                onArchived()
            }.onFailure {
                _uiState.update { it.copy(errorMessageRes = R.string.pocket_form_error_save) }
            }
        }
    }

    fun restorePocket(pocketId: String) {
        viewModelScope.launch {
            runCatching {
                pocketRepository.setArchived(pocketId, archived = false)
            }.onFailure {
                _uiState.update { it.copy(errorMessageRes = R.string.pocket_form_error_save) }
            }
        }
    }

    private fun triggerFormError(@StringRes errorRes: Int) {
        _uiState.update {
            it.copy(
                isSubmittingForm = false,
                formSubmitSucceeded = false,
                formErrorRes = errorRes,
                formShakeTrigger = it.formShakeTrigger + 1,
            )
        }
    }

    companion object {
        const val FORM_TYPE_REGULAR = "regular"
        const val FORM_TYPE_SAVINGS = "savings"
        const val FORM_TYPE_CASH = "cash"
        const val MAX_POCKET_NAME_LENGTH = 30
    }
}

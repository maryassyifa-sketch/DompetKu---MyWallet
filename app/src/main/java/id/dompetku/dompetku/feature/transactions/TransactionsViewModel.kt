package id.dompetku.dompetku.feature.transactions

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import dagger.hilt.android.lifecycle.HiltViewModel
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.util.RupiahFormat
import id.dompetku.dompetku.data.Categories
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.model.TransactionEntry
import id.dompetku.dompetku.data.repository.ArchivedPocketException
import id.dompetku.dompetku.data.repository.InsufficientBalanceException
import id.dompetku.dompetku.data.repository.InvalidTransactionAmountException
import id.dompetku.dompetku.data.repository.InvalidTransactionNoteException
import id.dompetku.dompetku.data.repository.PocketNotFoundException
import id.dompetku.dompetku.data.repository.PocketRepository
import id.dompetku.dompetku.data.repository.SamePocketTransferException
import id.dompetku.dompetku.data.repository.TransactionReceipt
import id.dompetku.dompetku.data.repository.TransactionRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

enum class HistoryTypeFilter {
    ALL,
    INCOME,
    EXPENSE,
    TRANSFER,
}

data class TransactionsUiState(
    val isLoading: Boolean = true,
    val transactions: List<TransactionEntry> = emptyList(),
    val activePockets: List<Pocket> = emptyList(),
    val allPocketsMap: Map<String, Pocket> = emptyMap(),
    val searchQuery: String = "",
    val selectedTypeFilter: HistoryTypeFilter = HistoryTypeFilter.ALL,
    val selectedPocketFilterId: String? = null,
    @param:StringRes val loadErrorRes: Int? = null,
    val isSubmitting: Boolean = false,
    val submitSucceeded: Boolean = false,
    @param:StringRes val formErrorRes: Int? = null,
    val formErrorPocketName: String? = null,
    val formErrorAvailableFormatted: String? = null,
    val formShakeTrigger: Int = 0,
    val savedReceipt: TransactionReceipt? = null,
) {
    val pocketNamesMap: Map<String, String>
        get() = allPocketsMap.mapValues { it.value.name }

    val filteredHistory: List<TransactionEntry>
        get() {
            val query = searchQuery.trim().lowercase()
            return transactions.filter { tx ->
                val matchesType = when (selectedTypeFilter) {
                    HistoryTypeFilter.ALL -> true
                    HistoryTypeFilter.INCOME -> tx.type == TransactionEntry.TYPE_INCOME
                    HistoryTypeFilter.EXPENSE -> tx.type == TransactionEntry.TYPE_EXPENSE
                    HistoryTypeFilter.TRANSFER -> tx.type == TransactionEntry.TYPE_TRANSFER
                }
                val matchesPocket = selectedPocketFilterId == null ||
                    tx.pocketId == selectedPocketFilterId ||
                    tx.toPocketId == selectedPocketFilterId
                val fromName = allPocketsMap[tx.pocketId]?.name.orEmpty().lowercase()
                val toName = tx.toPocketId?.let { allPocketsMap[it]?.name }.orEmpty().lowercase()
                val catKey = tx.categoryKey.orEmpty().lowercase()
                val note = tx.note.orEmpty().lowercase()
                val matchesQuery = query.isEmpty() ||
                    note.contains(query) ||
                    catKey.contains(query) ||
                    fromName.contains(query) ||
                    toName.contains(query)
                matchesType && matchesPocket && matchesQuery
            }
        }

    val filteredTotalIncome: Long
        get() = filteredHistory
            .filter { it.type == TransactionEntry.TYPE_INCOME }
            .sumOf { it.amount }

    val filteredTotalExpense: Long
        get() = filteredHistory
            .filter { it.type == TransactionEntry.TYPE_EXPENSE }
            .sumOf { it.amount }

    fun transactionsForPocket(pocketId: String): List<TransactionEntry> =
        transactions.filter { it.pocketId == pocketId || it.toPocketId == pocketId }
}

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val pocketRepository: PocketRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionsUiState())
    val uiState: StateFlow<TransactionsUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        startObserving()
    }

    fun startObserving() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadErrorRes = null) }
        observeJob = viewModelScope.launch {
            combine(
                transactionRepository.observeAll(),
                pocketRepository.observeAllRaw(),
            ) { txList, allPockets ->
                txList to allPockets
            }
                .catch {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadErrorRes = R.string.state_error_default,
                        )
                    }
                }
                .collect { (txList, allPockets) ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            transactions = txList,
                            activePockets = allPockets.filter { p -> !p.archived },
                            allPocketsMap = allPockets.associateBy { p -> p.id },
                            loadErrorRes = null,
                        )
                    }
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onTypeFilterSelected(filter: HistoryTypeFilter) {
        _uiState.update { it.copy(selectedTypeFilter = filter) }
    }

    fun onPocketFilterSelected(pocketId: String?) {
        _uiState.update { it.copy(selectedPocketFilterId = pocketId) }
    }

    fun resetFormState() {
        _uiState.update {
            it.copy(
                isSubmitting = false,
                submitSucceeded = false,
                formErrorRes = null,
                formErrorPocketName = null,
                formErrorAvailableFormatted = null,
                savedReceipt = null,
            )
        }
    }

    fun clearFormError() {
        _uiState.update {
            it.copy(
                formErrorRes = null,
                formErrorPocketName = null,
                formErrorAvailableFormatted = null,
            )
        }
    }

    fun submitIncomeOrExpense(
        type: String,
        amountDigits: String,
        pocketId: String?,
        categoryKey: String?,
        note: String,
        occurredAtMillis: Long,
    ) {
        if (_uiState.value.isSubmitting) return

        val amount = RupiahFormat.parseToLong(amountDigits)
        if (amount <= 0L) {
            triggerError(R.string.trx_error_amount_zero)
            return
        }
        if (pocketId.isNullOrBlank()) {
            triggerError(R.string.trx_error_no_pocket)
            return
        }
        if (note.trim().length > TransactionEntry.MAX_NOTE_LENGTH) {
            triggerError(R.string.trx_error_note_too_long)
            return
        }

        val selectedPocket = _uiState.value.activePockets.firstOrNull { it.id == pocketId }
        if (type == TransactionEntry.TYPE_EXPENSE && selectedPocket != null && selectedPocket.balance < amount) {
            triggerInsufficientBalance(selectedPocket.name, selectedPocket.balance)
            return
        }

        val resolvedCategory = categoryKey?.takeIf { Categories.findByKey(it) != null }
            ?: Categories.byType(type).first().key

        _uiState.update {
            it.copy(
                isSubmitting = true,
                submitSucceeded = false,
                formErrorRes = null,
                formErrorPocketName = null,
                formErrorAvailableFormatted = null,
            )
        }

        viewModelScope.launch {
            try {
                val receipt = transactionRepository.addIncomeOrExpense(
                    type = type,
                    amount = amount,
                    pocketId = pocketId,
                    categoryKey = resolvedCategory,
                    note = note,
                    occurredAt = Timestamp(Date(occurredAtMillis)),
                )
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitSucceeded = true,
                        savedReceipt = receipt,
                    )
                }
            } catch (e: InsufficientBalanceException) {
                triggerInsufficientBalance(e.pocketName, e.availableBalance)
            } catch (_: InvalidTransactionAmountException) {
                triggerError(R.string.trx_error_amount_zero)
            } catch (_: InvalidTransactionNoteException) {
                triggerError(R.string.trx_error_note_too_long)
            } catch (_: SamePocketTransferException) {
                triggerError(R.string.transfer_error_same_pocket)
            } catch (_: PocketNotFoundException) {
                triggerError(R.string.pocket_detail_not_found_title)
            } catch (_: ArchivedPocketException) {
                triggerError(R.string.pocket_detail_not_found_subtitle)
            } catch (_: Exception) {
                triggerError(R.string.trx_error_save)
            }
        }
    }

    fun validateTransferForConfirmation(
        fromPocketId: String?,
        toPocketId: String?,
        amountDigits: String,
        note: String,
    ): Boolean {
        if (fromPocketId.isNullOrBlank() || toPocketId.isNullOrBlank()) {
            triggerError(R.string.transfer_error_select_both)
            return false
        }
        if (fromPocketId == toPocketId) {
            triggerError(R.string.transfer_error_same_pocket)
            return false
        }
        val amount = RupiahFormat.parseToLong(amountDigits)
        if (amount <= 0L) {
            triggerError(R.string.trx_error_amount_zero)
            return false
        }
        if (note.trim().length > TransactionEntry.MAX_NOTE_LENGTH) {
            triggerError(R.string.trx_error_note_too_long)
            return false
        }
        val fromPocket = _uiState.value.activePockets.firstOrNull { it.id == fromPocketId }
        if (fromPocket == null) {
            triggerError(R.string.pocket_detail_not_found_title)
            return false
        }
        if (fromPocket.balance < amount) {
            triggerInsufficientBalance(fromPocket.name, fromPocket.balance)
            return false
        }
        clearFormError()
        return true
    }

    fun submitTransfer(
        fromPocketId: String?,
        toPocketId: String?,
        amountDigits: String,
        note: String,
    ) {
        if (_uiState.value.isSubmitting) return
        if (!validateTransferForConfirmation(fromPocketId, toPocketId, amountDigits, note)) return

        val amount = RupiahFormat.parseToLong(amountDigits)
        val safeFromId = fromPocketId ?: return
        val safeToId = toPocketId ?: return

        _uiState.update {
            it.copy(
                isSubmitting = true,
                submitSucceeded = false,
                formErrorRes = null,
                formErrorPocketName = null,
                formErrorAvailableFormatted = null,
            )
        }

        viewModelScope.launch {
            try {
                val receipt = transactionRepository.transfer(
                    fromPocketId = safeFromId,
                    toPocketId = safeToId,
                    amount = amount,
                    note = note,
                )
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitSucceeded = true,
                        savedReceipt = receipt,
                    )
                }
            } catch (e: InsufficientBalanceException) {
                triggerInsufficientBalance(e.pocketName, e.availableBalance)
            } catch (_: SamePocketTransferException) {
                triggerError(R.string.transfer_error_same_pocket)
            } catch (_: InvalidTransactionAmountException) {
                triggerError(R.string.trx_error_amount_zero)
            } catch (_: InvalidTransactionNoteException) {
                triggerError(R.string.trx_error_note_too_long)
            } catch (_: PocketNotFoundException) {
                triggerError(R.string.pocket_detail_not_found_title)
            } catch (_: ArchivedPocketException) {
                triggerError(R.string.pocket_detail_not_found_subtitle)
            } catch (_: Exception) {
                triggerError(R.string.trx_error_save)
            }
        }
    }

    private fun triggerError(@StringRes errorRes: Int) {
        _uiState.update {
            it.copy(
                isSubmitting = false,
                submitSucceeded = false,
                formErrorRes = errorRes,
                formErrorPocketName = null,
                formErrorAvailableFormatted = null,
                formShakeTrigger = it.formShakeTrigger + 1,
            )
        }
    }

    private fun triggerInsufficientBalance(pocketName: String, availableBalance: Long) {
        _uiState.update {
            it.copy(
                isSubmitting = false,
                submitSucceeded = false,
                formErrorRes = R.string.trx_error_insufficient_balance,
                formErrorPocketName = pocketName,
                formErrorAvailableFormatted = RupiahFormat.format(availableBalance),
                formShakeTrigger = it.formShakeTrigger + 1,
            )
        }
    }
}

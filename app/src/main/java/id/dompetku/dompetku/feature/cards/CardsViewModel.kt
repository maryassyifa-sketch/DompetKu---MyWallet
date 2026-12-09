package id.dompetku.dompetku.feature.cards

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.dompetku.dompetku.R
import id.dompetku.dompetku.data.model.CardItem
import id.dompetku.dompetku.data.model.Pocket
import id.dompetku.dompetku.data.repository.CardHolderNameTooLongException
import id.dompetku.dompetku.data.repository.CardRepository
import id.dompetku.dompetku.data.repository.CardRules
import id.dompetku.dompetku.data.repository.EmptyCardHolderNameException
import id.dompetku.dompetku.data.repository.InvalidCardLast4Exception
import id.dompetku.dompetku.data.repository.MissingCardPocketException
import id.dompetku.dompetku.data.repository.PocketRepository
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

data class CardsUiState(
    val isLoading: Boolean = true,
    val cards: List<CardItem> = emptyList(),
    val activePockets: List<Pocket> = emptyList(),
    val allPocketsMap: Map<String, Pocket> = emptyMap(),
    val defaultHolderName: String = "",
    val hideBalance: Boolean = false,
    @param:StringRes val loadErrorRes: Int? = null,
    val isSubmitting: Boolean = false,
    val submitSucceeded: Boolean = false,
    @param:StringRes val formErrorRes: Int? = null,
    val formShakeTrigger: Int = 0,
    val createdCard: CardItem? = null,
    val isDeletingCardId: String? = null,
    @param:StringRes val actionErrorRes: Int? = null,
) {
    val featuredCard: CardItem?
        get() = cards.firstOrNull()

    val primaryPocket: Pocket?
        get() = activePockets.firstOrNull { it.primary } ?: activePockets.firstOrNull()

    fun pocketFor(card: CardItem): Pocket? = allPocketsMap[card.pocketId]
}

@HiltViewModel
class CardsViewModel @Inject constructor(
    private val cardRepository: CardRepository,
    private val pocketRepository: PocketRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CardsUiState())
    val uiState: StateFlow<CardsUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        startObserving()
    }

    fun startObserving() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadErrorRes = null) }
        observeJob = viewModelScope.launch {
            combine(
                cardRepository.observeAll(),
                pocketRepository.observeAllRaw(),
                userRepository.observeCurrentUser(),
            ) { cards, allPockets, user ->
                Triple(cards, allPockets, user)
            }
                .catch {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadErrorRes = R.string.cards_error_load,
                        )
                    }
                }
                .collect { (cards, allPockets, user) ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            cards = cards,
                            activePockets = allPockets.filter { p -> !p.archived },
                            allPocketsMap = allPockets.associateBy { p -> p.id },
                            defaultHolderName = user?.displayName.orEmpty(),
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

    fun resetFormState() {
        _uiState.update {
            it.copy(
                isSubmitting = false,
                submitSucceeded = false,
                formErrorRes = null,
                createdCard = null,
            )
        }
    }

    fun clearFormError() {
        _uiState.update { it.copy(formErrorRes = null) }
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionErrorRes = null) }
    }

    fun createCard(
        holderName: String,
        pocketId: String?,
        last4: String?,
        theme: String,
    ) {
        if (_uiState.value.isSubmitting) return

        // Validasi cepat di sisi klien sebelum menyentuh Firestore
        try {
            CardRules.validateHolderName(holderName)
            CardRules.validatePocketId(pocketId)
            CardRules.validateLast4(last4)
            CardRules.validateTheme(theme)
        } catch (_: EmptyCardHolderNameException) {
            triggerFormError(R.string.cards_error_holder_empty)
            return
        } catch (_: CardHolderNameTooLongException) {
            triggerFormError(R.string.cards_error_holder_too_long)
            return
        } catch (_: MissingCardPocketException) {
            triggerFormError(R.string.cards_error_pocket_empty)
            return
        } catch (_: InvalidCardLast4Exception) {
            triggerFormError(R.string.cards_error_last4_invalid)
            return
        } catch (_: Exception) {
            triggerFormError(R.string.cards_error_save)
            return
        }

        _uiState.update {
            it.copy(
                isSubmitting = true,
                submitSucceeded = false,
                formErrorRes = null,
            )
        }

        viewModelScope.launch {
            try {
                val created = cardRepository.create(
                    holderName = holderName,
                    pocketId = pocketId,
                    last4 = last4,
                    theme = theme,
                )
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitSucceeded = true,
                        createdCard = created,
                    )
                }
            } catch (_: EmptyCardHolderNameException) {
                triggerFormError(R.string.cards_error_holder_empty)
            } catch (_: CardHolderNameTooLongException) {
                triggerFormError(R.string.cards_error_holder_too_long)
            } catch (_: MissingCardPocketException) {
                triggerFormError(R.string.cards_error_pocket_empty)
            } catch (_: InvalidCardLast4Exception) {
                triggerFormError(R.string.cards_error_last4_invalid)
            } catch (_: Exception) {
                triggerFormError(R.string.cards_error_save)
            }
        }
    }

    fun deleteCard(cardId: String, onDeleted: () -> Unit = {}) {
        if (_uiState.value.isDeletingCardId != null) return
        _uiState.update { it.copy(isDeletingCardId = cardId, actionErrorRes = null) }
        viewModelScope.launch {
            try {
                cardRepository.delete(cardId)
                _uiState.update { it.copy(isDeletingCardId = null) }
                onDeleted()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isDeletingCardId = null,
                        actionErrorRes = R.string.cards_error_delete,
                    )
                }
            }
        }
    }

    private fun triggerFormError(@StringRes errorRes: Int) {
        _uiState.update {
            it.copy(
                isSubmitting = false,
                submitSucceeded = false,
                formErrorRes = errorRes,
                formShakeTrigger = it.formShakeTrigger + 1,
            )
        }
    }
}

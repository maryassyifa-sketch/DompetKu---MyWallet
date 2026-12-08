package id.dompetku.dompetku.feature.pin

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.security.AppLockObserver
import id.dompetku.dompetku.core.security.PinManager
import id.dompetku.dompetku.core.security.PinVerifyResult
import id.dompetku.dompetku.data.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.ceil

enum class CreatePinStep {
    ENTER_NEW,
    CONFIRM_NEW,
}

data class PinUiState(
    val hasPin: Boolean? = null,
    val isLocked: Boolean = true,

    // Create PIN state
    val createStep: CreatePinStep = CreatePinStep.ENTER_NEW,
    val createPinInput: String = "",
    val isSavingPin: Boolean = false,
    @param:StringRes val createErrorRes: Int? = null,
    val createShakeTrigger: Int = 0,
    val showCorruptedNotice: Boolean = false,

    // Enter PIN state
    val enterPinInput: String = "",
    val isVerifyingPin: Boolean = false,
    val isSigningOut: Boolean = false,
    val failCount: Int = 0,
    val remainingAttempts: Int = PinManager.MAX_ATTEMPTS,
    val lockoutSecondsRemaining: Int = 0,
    @param:StringRes val enterErrorRes: Int? = null,
    val enterErrorFormatArg: Int? = null,
    val enterShakeTrigger: Int = 0,
    val showForgotPinDialog: Boolean = false,
) {
    val isLockedOut: Boolean
        get() = lockoutSecondsRemaining > 0

    val canInputCreate: Boolean
        get() = !isSavingPin && !isSigningOut && createPinInput.length < PinManager.PIN_LENGTH

    val canInputEnter: Boolean
        get() = !isVerifyingPin && !isSigningOut && !isLockedOut && enterPinInput.length < PinManager.PIN_LENGTH
}

sealed interface PinNavEvent {
    data object PinCreated : PinNavEvent
    data object PinUnlocked : PinNavEvent
    data object ForcedSignOut : PinNavEvent
    data object ForgotPinSignOut : PinNavEvent
}

@HiltViewModel
class PinViewModel @Inject constructor(
    private val pinManager: PinManager,
    private val appLockObserver: AppLockObserver,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PinUiState(isLocked = appLockObserver.isLocked.value),
    )
    val uiState: StateFlow<PinUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<PinNavEvent>(extraBufferCapacity = 4)
    val navEvents: SharedFlow<PinNavEvent> = _navEvents.asSharedFlow()

    // Disimpan sementara hanya selama alur konfirmasi buat PIN dan langsung dihapus setelah selesai.
    private var pendingFirstPin: String? = null
    private var lockoutCountdownJob: Job? = null
    private var refreshLockoutJob: Job? = null
    private var stepTransitionJob: Job? = null

    init {
        viewModelScope.launch {
            pinManager.hasPinFlow.collect { hasPin ->
                _uiState.update { it.copy(hasPin = hasPin) }
            }
        }
        viewModelScope.launch {
            appLockObserver.isLocked.collect { locked ->
                _uiState.update { it.copy(isLocked = locked) }
                if (locked) {
                    refreshLockoutState()
                }
            }
        }
        authRepository.currentUser?.uid?.let { uid ->
            viewModelScope.launch {
                pinManager.clearPinIfDifferentUser(uid)
            }
        }
    }

    suspend fun ensurePinBelongsToUser(uid: String): Boolean {
        val cleared = pinManager.clearPinIfDifferentUser(uid)
        if (cleared) {
            _uiState.update { it.copy(hasPin = false) }
        }
        return !cleared && pinManager.hasPin()
    }

    fun onSignOutHandled() {
        _uiState.update { it.copy(isSigningOut = false) }
    }

    fun resetCreateFlow() {
        stepTransitionJob?.cancel()
        pendingFirstPin = null
        _uiState.update {
            it.copy(
                createStep = CreatePinStep.ENTER_NEW,
                createPinInput = "",
                isSavingPin = false,
                createErrorRes = null,
            )
        }
    }

    fun onCreateDigit(digit: String) {
        val state = _uiState.value
        if (!state.canInputCreate || digit.length != 1 || digit[0] !in '0'..'9') return

        val nextInput = state.createPinInput + digit
        _uiState.update {
            it.copy(
                createPinInput = nextInput,
                createErrorRes = null,
                showCorruptedNotice = false,
            )
        }

        if (nextInput.length == PinManager.PIN_LENGTH) {
            when (state.createStep) {
                CreatePinStep.ENTER_NEW -> advanceToConfirmStep(nextInput)
                CreatePinStep.CONFIRM_NEW -> confirmAndSavePin(nextInput)
            }
        }
    }

    fun onCreateBackspace() {
        val state = _uiState.value
        if (state.isSavingPin || state.createPinInput.isEmpty()) return
        stepTransitionJob?.cancel()
        _uiState.update {
            it.copy(
                createPinInput = it.createPinInput.dropLast(1),
                createErrorRes = null,
            )
        }
    }

    fun onCreateBackToStepOne() {
        if (_uiState.value.isSavingPin) return
        stepTransitionJob?.cancel()
        pendingFirstPin = null
        _uiState.update {
            it.copy(
                createStep = CreatePinStep.ENTER_NEW,
                createPinInput = "",
                createErrorRes = null,
            )
        }
    }

    private fun advanceToConfirmStep(firstPin: String) {
        stepTransitionJob?.cancel()
        stepTransitionJob = viewModelScope.launch {
            // Jeda singkat agar animasi pop titik ke-6 terlihat halus sebelum berpindah langkah.
            delay(140L)
            if (_uiState.value.createPinInput != firstPin ||
                _uiState.value.createStep != CreatePinStep.ENTER_NEW
            ) {
                return@launch
            }
            pendingFirstPin = firstPin
            _uiState.update {
                it.copy(
                    createStep = CreatePinStep.CONFIRM_NEW,
                    createPinInput = "",
                    createErrorRes = null,
                )
            }
        }
    }

    private fun confirmAndSavePin(confirmationPin: String) {
        val expected = pendingFirstPin
        if (expected == null) {
            resetCreateFlow()
            return
        }
        if (expected != confirmationPin) {
            _uiState.update {
                it.copy(
                    createPinInput = "",
                    createErrorRes = R.string.pin_create_mismatch,
                    createShakeTrigger = it.createShakeTrigger + 1,
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isSavingPin = true,
                createErrorRes = null,
            )
        }

        viewModelScope.launch {
            try {
                pinManager.setPin(
                    pin = confirmationPin,
                    ownerUid = authRepository.currentUser?.uid,
                )
                pendingFirstPin = null
                appLockObserver.unlock()
                _uiState.update {
                    it.copy(
                        hasPin = true,
                        isLocked = false,
                        isSigningOut = false,
                        createStep = CreatePinStep.ENTER_NEW,
                        createPinInput = "",
                        isSavingPin = false,
                        createErrorRes = null,
                        showCorruptedNotice = false,
                    )
                }
                _navEvents.tryEmit(PinNavEvent.PinCreated)
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        createPinInput = "",
                        isSavingPin = false,
                        createErrorRes = R.string.pin_create_save_error,
                        createShakeTrigger = it.createShakeTrigger + 1,
                    )
                }
            }
        }
    }

    fun refreshLockoutState(clearInput: Boolean = true) {
        refreshLockoutJob?.cancel()
        refreshLockoutJob = viewModelScope.launch {
            val lockoutState = pinManager.getLockoutState()
            applyLockoutState(lockoutState = lockoutState, clearInput = clearInput)
            if (lockoutState.isLockedOut) {
                startLockoutCountdown()
            } else {
                lockoutCountdownJob?.cancel()
            }
        }
    }

    private fun applyLockoutState(
        lockoutState: id.dompetku.dompetku.core.security.PinLockoutState,
        clearInput: Boolean,
    ) {
        val remainingSec = millisToCeilSeconds(lockoutState.remainingLockoutMillis)
        _uiState.update {
            it.copy(
                enterPinInput = if (clearInput || remainingSec > 0) "" else it.enterPinInput,
                failCount = lockoutState.failCount,
                remainingAttempts = lockoutState.remainingAttempts,
                lockoutSecondsRemaining = remainingSec,
                enterErrorRes = when {
                    remainingSec > 0 -> null
                    lockoutState.failCount == PinManager.MAX_ATTEMPTS - 1 ->
                        R.string.pin_enter_last_attempt_warning
                    lockoutState.failCount > 0 -> R.string.pin_enter_wrong_remaining
                    else -> null
                },
                enterErrorFormatArg = if (remainingSec == 0 &&
                    lockoutState.failCount in 1..(PinManager.MAX_ATTEMPTS - 2)
                ) {
                    lockoutState.remainingAttempts
                } else {
                    null
                },
            )
        }
    }

    fun onEnterDigit(digit: String) {
        val state = _uiState.value
        if (!state.canInputEnter || digit.length != 1 || digit[0] !in '0'..'9') return

        val nextInput = state.enterPinInput + digit
        _uiState.update {
            it.copy(
                enterPinInput = nextInput,
                enterErrorRes = if (it.failCount == PinManager.MAX_ATTEMPTS - 1) {
                    it.enterErrorRes
                } else {
                    null
                },
            )
        }

        if (nextInput.length == PinManager.PIN_LENGTH) {
            verifyEnteredPin(nextInput)
        }
    }

    fun onEnterBackspace() {
        val state = _uiState.value
        if (state.isVerifyingPin || state.isLockedOut || state.enterPinInput.isEmpty()) return
        _uiState.update {
            it.copy(enterPinInput = it.enterPinInput.dropLast(1))
        }
    }

    private fun verifyEnteredPin(candidatePin: String) {
        _uiState.update { it.copy(isVerifyingPin = true) }

        viewModelScope.launch {
            when (val result = pinManager.verify(candidatePin)) {
                PinVerifyResult.Success -> {
                    lockoutCountdownJob?.cancel()
                    appLockObserver.unlock()
                    _uiState.update {
                        it.copy(
                            isLocked = false,
                            enterPinInput = "",
                            isVerifyingPin = false,
                            failCount = 0,
                            remainingAttempts = PinManager.MAX_ATTEMPTS,
                            lockoutSecondsRemaining = 0,
                            enterErrorRes = null,
                            enterErrorFormatArg = null,
                        )
                    }
                    _navEvents.tryEmit(PinNavEvent.PinUnlocked)
                }

                is PinVerifyResult.Wrong -> {
                    val isLastAttempt = result.remainingAttempts == 1
                    _uiState.update {
                        it.copy(
                            enterPinInput = "",
                            isVerifyingPin = false,
                            failCount = result.failCount,
                            remainingAttempts = result.remainingAttempts,
                            enterErrorRes = if (isLastAttempt) {
                                R.string.pin_enter_last_attempt_warning
                            } else {
                                R.string.pin_enter_wrong_remaining
                            },
                            enterErrorFormatArg = if (isLastAttempt) null else result.remainingAttempts,
                            enterShakeTrigger = it.enterShakeTrigger + 1,
                        )
                    }
                }

                is PinVerifyResult.LockedOut -> {
                    val seconds = millisToCeilSeconds(result.remainingMillis)
                    _uiState.update {
                        it.copy(
                            enterPinInput = "",
                            isVerifyingPin = false,
                            failCount = result.failCount,
                            remainingAttempts = (PinManager.MAX_ATTEMPTS - result.failCount).coerceAtLeast(0),
                            lockoutSecondsRemaining = seconds,
                            enterErrorRes = null,
                            enterErrorFormatArg = null,
                            enterShakeTrigger = it.enterShakeTrigger + 1,
                        )
                    }
                    startLockoutCountdown()
                }

                PinVerifyResult.MaxAttemptsExceeded -> {
                    lockoutCountdownJob?.cancel()
                    refreshLockoutJob?.cancel()
                    _uiState.update {
                        it.copy(
                            hasPin = false,
                            isLocked = true,
                            isSigningOut = true,
                            enterPinInput = "",
                            isVerifyingPin = false,
                            failCount = 0,
                            remainingAttempts = PinManager.MAX_ATTEMPTS,
                            lockoutSecondsRemaining = 0,
                            enterErrorRes = null,
                            enterErrorFormatArg = null,
                        )
                    }
                    authRepository.signOut()
                    appLockObserver.lockNow()
                    _navEvents.tryEmit(PinNavEvent.ForcedSignOut)
                }

                PinVerifyResult.CorruptedReset -> {
                    lockoutCountdownJob?.cancel()
                    pendingFirstPin = null
                    _uiState.update {
                        it.copy(
                            hasPin = false,
                            enterPinInput = "",
                            isVerifyingPin = false,
                            showCorruptedNotice = true,
                            enterErrorRes = null,
                        )
                    }
                }

                PinVerifyResult.NotSet -> {
                    _uiState.update {
                        it.copy(
                            hasPin = false,
                            enterPinInput = "",
                            isVerifyingPin = false,
                        )
                    }
                }
            }
        }
    }

    fun onForgotPinClick() {
        _uiState.update { it.copy(showForgotPinDialog = true) }
    }

    fun dismissForgotPinDialog() {
        _uiState.update { it.copy(showForgotPinDialog = false) }
    }

    fun confirmForgotPin() {
        if (_uiState.value.isSigningOut) return
        viewModelScope.launch {
            lockoutCountdownJob?.cancel()
            refreshLockoutJob?.cancel()
            pendingFirstPin = null
            _uiState.update {
                it.copy(
                    isSigningOut = true,
                    showForgotPinDialog = false,
                    enterPinInput = "",
                    isVerifyingPin = false,
                )
            }
            // Keluar dari sesi Firebase LEBIH DULU sebelum menghapus PIN agar penjaga navigasi
            // tidak sempat berkedip ke CreatePinScreen.
            authRepository.signOut()
            pinManager.clearPin()
            appLockObserver.lockNow()
            _uiState.update {
                it.copy(
                    hasPin = false,
                    isLocked = true,
                    failCount = 0,
                    remainingAttempts = PinManager.MAX_ATTEMPTS,
                    lockoutSecondsRemaining = 0,
                    enterErrorRes = null,
                    enterErrorFormatArg = null,
                )
            }
            _navEvents.tryEmit(PinNavEvent.ForgotPinSignOut)
        }
    }

    private fun startLockoutCountdown() {
        lockoutCountdownJob?.cancel()
        lockoutCountdownJob = viewModelScope.launch {
            while (true) {
                val lockoutState = pinManager.getLockoutState()
                val remainingMs = lockoutState.remainingLockoutMillis
                if (remainingMs <= 0L) {
                    applyLockoutState(lockoutState = lockoutState, clearInput = false)
                    break
                }
                _uiState.update {
                    it.copy(
                        lockoutSecondsRemaining = millisToCeilSeconds(remainingMs),
                        failCount = lockoutState.failCount,
                        remainingAttempts = lockoutState.remainingAttempts,
                    )
                }
                delay(remainingMs.coerceAtMost(500L).coerceAtLeast(50L))
            }
        }
    }

    private fun millisToCeilSeconds(millis: Long): Int {
        if (millis <= 0L) return 0
        return ceil(millis / 1000.0).toInt().coerceAtLeast(1)
    }

    override fun onCleared() {
        pendingFirstPin = null
        super.onCleared()
    }
}

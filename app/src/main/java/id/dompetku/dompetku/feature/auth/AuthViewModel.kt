package id.dompetku.dompetku.feature.auth

import android.app.Activity
import android.content.Context
import androidx.annotation.StringRes
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import id.dompetku.dompetku.R
import id.dompetku.dompetku.core.util.PhoneUtils
import id.dompetku.dompetku.data.model.AppUser
import id.dompetku.dompetku.data.repository.AuthRepository
import id.dompetku.dompetku.data.repository.GoogleSignInNotConfiguredException
import id.dompetku.dompetku.data.repository.PhoneAuthEvent
import id.dompetku.dompetku.data.repository.UserRepository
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

data class AuthUiState(
    val isAuthenticated: Boolean = false,
    val phoneDigits: String = "",
    val e164Phone: String = "",
    @param:StringRes val phoneErrorRes: Int? = null,
    val otpCode: String = "",
    val verificationId: String? = null,
    val resendSecondsRemaining: Int = 0,
    val isLoadingPhone: Boolean = false,
    val isLoadingGoogle: Boolean = false,
    val isVerifyingOtp: Boolean = false,
    val isSettingUpProfile: Boolean = false,
    @param:StringRes val errorMessageRes: Int? = null,
    val otpShakeTrigger: Int = 0,
) {
    val isBusy: Boolean
        get() = isLoadingPhone || isLoadingGoogle || isVerifyingOtp || isSettingUpProfile

    val canSubmitPhone: Boolean
        get() = PhoneUtils.isValidLocalDigits(phoneDigits) && !isBusy

    val canSubmitOtp: Boolean
        get() = otpCode.length == OTP_LENGTH && !isBusy

    val canResendOtp: Boolean
        get() = resendSecondsRemaining == 0 && !isBusy && e164Phone.isNotBlank()

    companion object {
        const val OTP_LENGTH = 6
    }
}

sealed interface AuthNavEvent {
    data object NavigateToOtp : AuthNavEvent
    data class Authenticated(val uid: String) : AuthNavEvent
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    @param:ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(isAuthenticated = authRepository.currentUser != null),
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<AuthNavEvent>(extraBufferCapacity = 4)
    val navEvents: SharedFlow<AuthNavEvent> = _navEvents.asSharedFlow()

    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var countdownJob: Job? = null
    private var phoneVerifyJob: Job? = null
    private var isActiveSignInFlow: Boolean = false
    private var lastAttemptedAuthMethod: String? = null

    val currentUserUid: String?
        get() = authRepository.currentUser?.uid

    init {
        viewModelScope.launch {
            authRepository.authStateFlow.collect { user ->
                if (!isActiveSignInFlow) {
                    _uiState.update { it.copy(isAuthenticated = user != null) }
                }
            }
        }
        // Jaring pengaman idempoten: jika app pernah tertutup paksa tepat setelah Auth berhasil
        // namun sebelum dokumen users/{uid} sempat tersimpan, lengkapi secara diam-diam tanpa memblokir mode offline.
        authRepository.currentUser?.let { existingUser ->
            viewModelScope.launch {
                val method = if (existingUser.phoneNumber.isNullOrBlank()) {
                    AppUser.AUTH_METHOD_GOOGLE
                } else {
                    AppUser.AUTH_METHOD_PHONE
                }
                runCatching {
                    userRepository.ensureUserDocument(
                        firebaseUser = existingUser,
                        authMethod = method,
                        defaultDisplayName = appContext.getString(R.string.auth_default_user_name),
                        mainPocketName = appContext.getString(R.string.auth_default_main_pocket_name),
                    )
                }
            }
        }
    }

    fun onPhoneDigitsChanged(rawInput: String) {
        val localDigits = PhoneUtils.extractLocalDigits(rawInput)
        _uiState.update {
            it.copy(
                phoneDigits = localDigits,
                phoneErrorRes = null,
                errorMessageRes = null,
            )
        }
    }

    fun sendOtp(activity: Activity) {
        val currentDigits = _uiState.value.phoneDigits
        if (currentDigits.isBlank()) {
            _uiState.update { it.copy(phoneErrorRes = R.string.auth_error_phone_empty) }
            return
        }
        val e164 = PhoneUtils.toE164(currentDigits)
        if (e164 == null) {
            _uiState.update { it.copy(phoneErrorRes = R.string.auth_error_phone_invalid) }
            return
        }

        requestPhoneVerification(
            e164Phone = e164,
            activity = activity,
            forceResendToken = null,
            navigateOnCodeSent = true,
        )
    }

    fun resendOtp(activity: Activity) {
        val state = _uiState.value
        if (!state.canResendOtp) return
        requestPhoneVerification(
            e164Phone = state.e164Phone,
            activity = activity,
            forceResendToken = resendToken,
            navigateOnCodeSent = false,
        )
    }

    private fun requestPhoneVerification(
        e164Phone: String,
        activity: Activity,
        forceResendToken: PhoneAuthProvider.ForceResendingToken?,
        navigateOnCodeSent: Boolean,
    ) {
        phoneVerifyJob?.cancel()
        isActiveSignInFlow = true
        _uiState.update {
            it.copy(
                e164Phone = e164Phone,
                isLoadingPhone = true,
                phoneErrorRes = null,
                errorMessageRes = null,
            )
        }

        phoneVerifyJob = viewModelScope.launch {
            try {
                authRepository.verifyPhoneNumber(
                    e164Phone = e164Phone,
                    activity = activity,
                    resendToken = forceResendToken,
                ).collect { event ->
                    when (event) {
                        is PhoneAuthEvent.CodeSent -> {
                            resendToken = event.resendToken
                            isActiveSignInFlow = false
                            _uiState.update {
                                it.copy(
                                    verificationId = event.verificationId,
                                    otpCode = "",
                                    isLoadingPhone = false,
                                    errorMessageRes = null,
                                )
                            }
                            startResendCountdown()
                            if (navigateOnCodeSent) {
                                _navEvents.tryEmit(AuthNavEvent.NavigateToOtp)
                            }
                        }

                        is PhoneAuthEvent.VerificationCompleted -> {
                            val current = _uiState.value
                            if (current.isVerifyingOtp || current.isSettingUpProfile || current.isAuthenticated) {
                                return@collect
                            }
                            isActiveSignInFlow = true
                            val user = authRepository.signInWithPhoneCredential(event.credential)
                            completeUserSetup(user = user, authMethod = AppUser.AUTH_METHOD_PHONE)
                        }

                        is PhoneAuthEvent.VerificationFailed -> {
                            isActiveSignInFlow = false
                            _uiState.update {
                                it.copy(
                                    isLoadingPhone = false,
                                    errorMessageRes = mapPhoneError(event.exception),
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                isActiveSignInFlow = false
                _uiState.update {
                    it.copy(
                        isLoadingPhone = false,
                        errorMessageRes = mapPhoneError(e),
                    )
                }
            }
        }
    }

    fun onOtpCodeChanged(rawCode: String) {
        val digitsOnly = rawCode.filter { it.isDigit() }.take(AuthUiState.OTP_LENGTH)
        _uiState.update {
            it.copy(
                otpCode = digitsOnly,
                errorMessageRes = null,
            )
        }
        if (digitsOnly.length == AuthUiState.OTP_LENGTH && !_uiState.value.isBusy) {
            confirmOtp()
        }
    }

    fun confirmOtp() {
        val state = _uiState.value
        if (state.otpCode.length < AuthUiState.OTP_LENGTH) {
            _uiState.update {
                it.copy(
                    errorMessageRes = R.string.auth_error_otp_incomplete,
                    otpShakeTrigger = it.otpShakeTrigger + 1,
                )
            }
            return
        }
        val verificationId = state.verificationId
        if (verificationId.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    errorMessageRes = R.string.auth_error_session_missing,
                    otpShakeTrigger = it.otpShakeTrigger + 1,
                )
            }
            return
        }

        phoneVerifyJob?.cancel()
        isActiveSignInFlow = true
        _uiState.update {
            it.copy(
                isVerifyingOtp = true,
                errorMessageRes = null,
            )
        }

        viewModelScope.launch {
            try {
                val user = authRepository.confirmOtp(verificationId, state.otpCode)
                completeUserSetup(user = user, authMethod = AppUser.AUTH_METHOD_PHONE)
            } catch (e: Exception) {
                isActiveSignInFlow = false
                _uiState.update {
                    it.copy(
                        isVerifyingOtp = false,
                        errorMessageRes = mapOtpError(e),
                        otpShakeTrigger = it.otpShakeTrigger + 1,
                    )
                }
            }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        if (_uiState.value.isBusy) return
        isActiveSignInFlow = true
        _uiState.update {
            it.copy(
                isLoadingGoogle = true,
                phoneErrorRes = null,
                errorMessageRes = null,
            )
        }

        viewModelScope.launch {
            try {
                val user = authRepository.signInWithGoogle(activityContext)
                completeUserSetup(user = user, authMethod = AppUser.AUTH_METHOD_GOOGLE)
            } catch (_: GetCredentialCancellationException) {
                isActiveSignInFlow = false
                _uiState.update { it.copy(isLoadingGoogle = false) }
            } catch (e: Exception) {
                isActiveSignInFlow = false
                _uiState.update {
                    it.copy(
                        isLoadingGoogle = false,
                        errorMessageRes = mapGoogleError(e),
                    )
                }
            }
        }
    }

    private suspend fun completeUserSetup(user: FirebaseUser, authMethod: String) {
        lastAttemptedAuthMethod = authMethod
        _uiState.update {
            it.copy(
                isLoadingPhone = false,
                isLoadingGoogle = false,
                isVerifyingOtp = false,
                isSettingUpProfile = true,
                errorMessageRes = null,
            )
        }

        try {
            userRepository.ensureUserDocument(
                firebaseUser = user,
                authMethod = authMethod,
                defaultDisplayName = appContext.getString(R.string.auth_default_user_name),
                mainPocketName = appContext.getString(R.string.auth_default_main_pocket_name),
            )
            countdownJob?.cancel()
            phoneVerifyJob?.cancel()
            isActiveSignInFlow = false
            _uiState.update {
                it.copy(
                    isAuthenticated = true,
                    isSettingUpProfile = false,
                    otpCode = "",
                    verificationId = null,
                    errorMessageRes = null,
                )
            }
            _navEvents.tryEmit(AuthNavEvent.Authenticated(user.uid))
        } catch (_: Exception) {
            isActiveSignInFlow = false
            _uiState.update {
                it.copy(
                    isSettingUpProfile = false,
                    errorMessageRes = R.string.auth_error_setup_profile,
                )
            }
        }
    }

    fun retryProfileSetup() {
        val currentUser = authRepository.currentUser ?: return
        val authMethod = lastAttemptedAuthMethod ?: if (currentUser.phoneNumber.isNullOrBlank()) {
            AppUser.AUTH_METHOD_GOOGLE
        } else {
            AppUser.AUTH_METHOD_PHONE
        }
        isActiveSignInFlow = true
        viewModelScope.launch {
            completeUserSetup(currentUser, authMethod)
        }
    }

    fun clearOtpAndError() {
        countdownJob?.cancel()
        phoneVerifyJob?.cancel()
        isActiveSignInFlow = false
        // Jika OTP sempat berhasil tetapi setup dokumen Firestore gagal lalu pengguna memilih kembali,
        // bersihkan sesi setengah jadi agar tidak melompati pembuatan dokumen saat buka ulang app.
        if (authRepository.currentUser != null && !_uiState.value.isAuthenticated) {
            authRepository.signOut()
        }
        _uiState.update {
            it.copy(
                otpCode = "",
                errorMessageRes = null,
                isVerifyingOtp = false,
                isLoadingPhone = false,
                isSettingUpProfile = false,
            )
        }
    }

    fun signOut() {
        countdownJob?.cancel()
        phoneVerifyJob?.cancel()
        resendToken = null
        lastAttemptedAuthMethod = null
        isActiveSignInFlow = false
        authRepository.signOut()
        _uiState.value = AuthUiState(isAuthenticated = false)
    }

    fun onPinSignOut(forced: Boolean) {
        countdownJob?.cancel()
        phoneVerifyJob?.cancel()
        resendToken = null
        lastAttemptedAuthMethod = null
        isActiveSignInFlow = false
        _uiState.value = AuthUiState(
            isAuthenticated = false,
            errorMessageRes = if (forced) R.string.auth_forced_logout_pin else null,
        )
    }

    fun showForcedLogoutNotice() {
        onPinSignOut(forced = true)
    }

    private fun startResendCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (seconds in RESEND_COOLDOWN_SECONDS downTo 0) {
                _uiState.update { it.copy(resendSecondsRemaining = seconds) }
                if (seconds > 0) delay(1_000L)
            }
        }
    }

    @StringRes
    private fun mapPhoneError(exception: Exception): Int = when (exception) {
        is FirebaseNetworkException -> R.string.auth_error_network
        is FirebaseTooManyRequestsException -> R.string.auth_error_too_many_requests
        is FirebaseAuthInvalidCredentialsException -> R.string.auth_error_phone_invalid
        else -> R.string.auth_error_phone_failed
    }

    @StringRes
    private fun mapOtpError(exception: Exception): Int = when (exception) {
        is FirebaseNetworkException -> R.string.auth_error_network
        is FirebaseTooManyRequestsException -> R.string.auth_error_too_many_requests
        is FirebaseAuthInvalidCredentialsException -> R.string.auth_error_otp_invalid
        else -> R.string.auth_error_otp_invalid
    }

    @StringRes
    private fun mapGoogleError(exception: Exception): Int = when (exception) {
        is GoogleSignInNotConfiguredException -> R.string.auth_error_google_not_configured
        is NoCredentialException -> R.string.auth_error_google_no_account
        is FirebaseNetworkException -> R.string.auth_error_network
        else -> R.string.auth_error_google_failed
    }

    companion object {
        private const val RESEND_COOLDOWN_SECONDS = 60
    }
}

package id.dompetku.dompetku.data.repository

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed interface PhoneAuthEvent {
    data class CodeSent(
        val verificationId: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken,
    ) : PhoneAuthEvent

    data class VerificationCompleted(
        val credential: PhoneAuthCredential,
    ) : PhoneAuthEvent

    data class VerificationFailed(
        val exception: Exception,
    ) : PhoneAuthEvent
}

class GoogleSignInNotConfiguredException : IllegalStateException("default_web_client_id belum tersedia")

@Singleton
class AuthRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
) {
    val currentUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    val authStateFlow: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser)
        awaitClose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    fun verifyPhoneNumber(
        e164Phone: String,
        activity: Activity,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    ): Flow<PhoneAuthEvent> = callbackFlow {
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                trySend(PhoneAuthEvent.VerificationCompleted(credential))
                close()
            }

            override fun onVerificationFailed(e: FirebaseException) {
                trySend(PhoneAuthEvent.VerificationFailed(e))
                close()
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken,
            ) {
                trySend(PhoneAuthEvent.CodeSent(verificationId, token))
            }

            override fun onCodeAutoRetrievalTimeOut(verificationId: String) {
                close()
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(firebaseAuth)
            .setPhoneNumber(e164Phone)
            .setTimeout(OTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (resendToken != null) {
            optionsBuilder.setForceResendingToken(resendToken)
        }

        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
        awaitClose { }
    }

    suspend fun confirmOtp(verificationId: String, smsCode: String): FirebaseUser {
        val credential = PhoneAuthProvider.getCredential(verificationId, smsCode)
        return signInWithPhoneCredential(credential)
    }

    suspend fun signInWithPhoneCredential(credential: PhoneAuthCredential): FirebaseUser {
        val result = firebaseAuth.signInWithCredential(credential).await()
        return requireNotNull(result.user) { "FirebaseUser tidak tersedia setelah verifikasi OTP" }
    }

    @SuppressLint("DiscouragedApi")
    suspend fun signInWithGoogle(activityContext: Context): FirebaseUser {
        val webClientIdResId = activityContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            activityContext.packageName,
        )
        val webClientId = if (webClientIdResId != 0) {
            activityContext.getString(webClientIdResId).takeIf { it.isNotBlank() }
        } else {
            null
        } ?: throw GoogleSignInNotConfiguredException()

        val credentialManager = CredentialManager.create(activityContext)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val response = credentialManager.getCredential(
            request = request,
            context = activityContext,
        )

        val credential = response.credential
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw IllegalStateException("Tipe kredensial Google tidak valid")
        }

        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
        return requireNotNull(authResult.user) { "FirebaseUser tidak tersedia setelah login Google" }
    }

    fun signOut() {
        firebaseAuth.signOut()
    }

    companion object {
        private const val OTP_TIMEOUT_SECONDS = 60L
    }
}

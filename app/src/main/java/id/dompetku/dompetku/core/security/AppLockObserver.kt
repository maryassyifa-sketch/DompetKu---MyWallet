package id.dompetku.dompetku.core.security

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Mengunci aplikasi secara otomatis jika berada di background selama >= 60 detik
 * (ARSITEKTUR.md bagian 1 & 7 - F02).
 * Didaftarkan pada ProcessLifecycleOwner di DompetkuApp.
 */
class AppLockObserver(
    private val elapsedRealtimeClock: () -> Long,
    private val lockTimeoutMs: Long = BACKGROUND_LOCK_TIMEOUT_MS,
) : DefaultLifecycleObserver {

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    @Volatile
    private var backgroundedAtMs: Long? = null

    override fun onStop(owner: LifecycleOwner) {
        backgroundedAtMs = elapsedRealtimeClock()
    }

    override fun onStart(owner: LifecycleOwner) {
        val stoppedAt = backgroundedAtMs ?: return
        backgroundedAtMs = null
        val elapsedMs = elapsedRealtimeClock() - stoppedAt
        if (elapsedMs < 0L || elapsedMs >= lockTimeoutMs) {
            _isLocked.value = true
        }
    }

    fun unlock() {
        backgroundedAtMs = null
        _isLocked.value = false
    }

    fun lockNow() {
        backgroundedAtMs = null
        _isLocked.value = true
    }

    companion object {
        const val BACKGROUND_LOCK_TIMEOUT_MS = 60_000L
    }
}

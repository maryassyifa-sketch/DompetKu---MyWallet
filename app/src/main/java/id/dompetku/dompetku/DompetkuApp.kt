package id.dompetku.dompetku

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.hilt.android.HiltAndroidApp
import id.dompetku.dompetku.core.security.AppLockObserver
import javax.inject.Inject

@HiltAndroidApp
class DompetkuApp : Application() {

    @Inject
    lateinit var appLockObserver: AppLockObserver

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(appLockObserver)
    }
}

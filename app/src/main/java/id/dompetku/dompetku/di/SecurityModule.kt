package id.dompetku.dompetku.di

import android.content.Context
import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.dompetku.dompetku.core.security.AppLockObserver
import id.dompetku.dompetku.core.security.KeystoreCrypto
import id.dompetku.dompetku.core.security.PinCipher
import id.dompetku.dompetku.core.security.PinManager
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    private const val PIN_DATASTORE_NAME = "dompetku_pin"

    @Provides
    @Singleton
    fun providePinDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { context.preferencesDataStoreFile(PIN_DATASTORE_NAME) },
        )
    }

    @Provides
    @Singleton
    fun providePinCipher(keystoreCrypto: KeystoreCrypto): PinCipher = keystoreCrypto

    @Provides
    @Singleton
    fun providePinManager(
        dataStore: DataStore<Preferences>,
        pinCipher: PinCipher,
    ): PinManager {
        return PinManager(
            dataStore = dataStore,
            pinCipher = pinCipher,
            clock = System::currentTimeMillis,
            computeDispatcher = Dispatchers.Default,
        )
    }

    @Provides
    @Singleton
    fun provideAppLockObserver(): AppLockObserver {
        return AppLockObserver(
            elapsedRealtimeClock = SystemClock::elapsedRealtime,
        )
    }
}

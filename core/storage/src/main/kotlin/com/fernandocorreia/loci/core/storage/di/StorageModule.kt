package com.fernandocorreia.loci.core.storage.di

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.fernandocorreia.loci.core.domain.ApplicationScope
import com.fernandocorreia.loci.core.storage.DataStorePendingInvite
import com.fernandocorreia.loci.core.storage.DataStoreSessionStore
import com.fernandocorreia.loci.core.storage.KeystoreTokenCipher
import com.fernandocorreia.loci.core.storage.PendingInvite
import com.fernandocorreia.loci.core.storage.SessionStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.plus

@Module
@InstallIn(SingletonComponent::class)
internal object StorageModule {
    /** The session has its own file, so clearing anything else never touches it, and the reverse. */
    @Provides
    @Singleton
    fun sessionStore(@ApplicationContext context: Context, @ApplicationScope scope: CoroutineScope): SessionStore =
        DataStoreSessionStore(
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                scope = scope + Dispatchers.IO,
            ) {
                context.preferencesDataStoreFile("session")
            },
            KeystoreTokenCipher(),
        )

    @Provides
    @Singleton
    fun pendingInvite(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
        clock: Clock,
    ): PendingInvite =
        DataStorePendingInvite(
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                scope = scope + Dispatchers.IO,
            ) {
                context.preferencesDataStoreFile("invite")
            },
            clock,
        )
}

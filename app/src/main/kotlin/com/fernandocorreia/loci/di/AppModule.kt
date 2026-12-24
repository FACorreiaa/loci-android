package com.fernandocorreia.loci.di

import android.os.Build
import com.fernandocorreia.loci.BuildConfig
import com.fernandocorreia.loci.core.domain.ApplicationScope
import com.fernandocorreia.loci.core.network.ApiConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
internal object AppModule {
    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides fun clock(): Clock = Clock.systemUTC()

    @Provides
    fun api(): ApiConfig =
        ApiConfig(
            baseUrl = BuildConfig.API_URL,
            userAgent =
                "Lugarly/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE}; ${Build.MODEL.ascii()})",
        )

    /** A header can only carry plain ASCII, and a phone's maker names it as they like. */
    private fun String.ascii(): String = filter { it in ' '..'~' }
}

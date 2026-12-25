package com.fernandocorreia.loci.core.network.di

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.network.ApiConfig
import com.fernandocorreia.loci.core.network.AuthorizedClient
import com.fernandocorreia.loci.core.network.Bare
import com.fernandocorreia.loci.core.network.SendOnce
import com.fernandocorreia.loci.core.network.TokenSource
import com.fernandocorreia.loci.core.network.apiClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {
    @Provides @Singleton @Bare fun bare(config: ApiConfig): ProtocolClientInterface = apiClient(config)

    @Provides
    @Singleton
    fun authorized(@Bare bare: ProtocolClientInterface, tokens: TokenSource): ProtocolClientInterface =
        AuthorizedClient(bare, tokens)

    @Provides
    @Singleton
    @SendOnce
    fun sendOnce(@Bare bare: ProtocolClientInterface, tokens: TokenSource): ProtocolClientInterface =
        AuthorizedClient(bare, tokens, repeats = false)
}

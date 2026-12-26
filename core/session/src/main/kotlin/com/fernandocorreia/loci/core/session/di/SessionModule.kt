package com.fernandocorreia.loci.core.session.di

import com.fernandocorreia.loci.core.domain.SessionEndCleaner
import com.fernandocorreia.loci.core.network.TokenSource
import com.fernandocorreia.loci.core.session.ConnectSessionServer
import com.fernandocorreia.loci.core.session.Devices
import com.fernandocorreia.loci.core.session.SessionManager
import com.fernandocorreia.loci.core.session.SessionServer
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.loci.core.session.TokenDevices
import com.fernandocorreia.loci.core.session.TokenKeeper
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
internal interface SessionModule {
    @Binds fun sessions(manager: SessionManager): Sessions

    @Binds fun devices(devices: TokenDevices): Devices

    @Binds fun tokens(keeper: TokenKeeper): TokenSource

    @Binds fun server(server: ConnectSessionServer): SessionServer

    @Multibinds fun cleaners(): Set<SessionEndCleaner>
}

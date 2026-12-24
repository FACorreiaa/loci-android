package com.fernandocorreia.loci.core.data.di

import com.fernandocorreia.loci.core.data.auth.AuthRepository
import com.fernandocorreia.loci.core.data.auth.ConnectAuthRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {
    @Binds fun auth(repository: ConnectAuthRepository): AuthRepository
}

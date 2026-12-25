package com.fernandocorreia.loci.core.data.di

import com.fernandocorreia.loci.core.data.account.AccountRepository
import com.fernandocorreia.loci.core.data.account.ConnectAccountRepository
import com.fernandocorreia.loci.core.data.account.ConnectPlanRepository
import com.fernandocorreia.loci.core.data.account.PlanRepository
import com.fernandocorreia.loci.core.data.auth.AuthRepository
import com.fernandocorreia.loci.core.data.auth.ConnectAuthRepository
import com.fernandocorreia.loci.core.data.progress.ConnectProgressRepository
import com.fernandocorreia.loci.core.data.progress.ProgressRepository
import com.fernandocorreia.loci.core.domain.SessionEndCleaner
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {
    @Binds fun auth(repository: ConnectAuthRepository): AuthRepository

    @Binds fun account(repository: ConnectAccountRepository): AccountRepository

    @Binds fun plan(repository: ConnectPlanRepository): PlanRepository

    @Binds @IntoSet fun planCleaner(repository: ConnectPlanRepository): SessionEndCleaner

    @Binds fun progress(repository: ConnectProgressRepository): ProgressRepository
}

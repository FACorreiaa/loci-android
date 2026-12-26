package com.fernandocorreia.loci.core.data.di

import com.fernandocorreia.loci.core.data.account.AccountDataRepository
import com.fernandocorreia.loci.core.data.account.AccountRepository
import com.fernandocorreia.loci.core.data.account.ConnectAccountDataRepository
import com.fernandocorreia.loci.core.data.account.ConnectAccountRepository
import com.fernandocorreia.loci.core.data.account.ConnectPlanRepository
import com.fernandocorreia.loci.core.data.account.ConnectSecurityRepository
import com.fernandocorreia.loci.core.data.account.ConnectTwoFactorRepository
import com.fernandocorreia.loci.core.data.account.PlanRepository
import com.fernandocorreia.loci.core.data.account.SecurityRepository
import com.fernandocorreia.loci.core.data.account.TwoFactorRepository
import com.fernandocorreia.loci.core.data.auth.AuthRepository
import com.fernandocorreia.loci.core.data.auth.ConnectAuthRepository
import com.fernandocorreia.loci.core.data.planning.ConnectLabelRepository
import com.fernandocorreia.loci.core.data.planning.ConnectTravelProfileRepository
import com.fernandocorreia.loci.core.data.planning.LabelRepository
import com.fernandocorreia.loci.core.data.planning.TravelProfileRepository
import com.fernandocorreia.loci.core.data.progress.ConnectProgressRepository
import com.fernandocorreia.loci.core.data.progress.ProgressRepository
import com.fernandocorreia.loci.core.data.social.ConnectInviteRepository
import com.fernandocorreia.loci.core.data.social.InviteRepository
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

    @Binds fun security(repository: ConnectSecurityRepository): SecurityRepository

    @Binds fun twoFactor(repository: ConnectTwoFactorRepository): TwoFactorRepository

    @Binds fun accountData(repository: ConnectAccountDataRepository): AccountDataRepository

    @Binds fun invite(repository: ConnectInviteRepository): InviteRepository

    @Binds fun travelProfiles(repository: ConnectTravelProfileRepository): TravelProfileRepository

    @Binds fun labels(repository: ConnectLabelRepository): LabelRepository

    @Binds fun progress(repository: ConnectProgressRepository): ProgressRepository
}

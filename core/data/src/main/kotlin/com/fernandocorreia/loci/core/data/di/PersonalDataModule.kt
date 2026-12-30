package com.fernandocorreia.loci.core.data.di

import com.fernandocorreia.loci.core.data.learning.ConnectMemoryRepository
import com.fernandocorreia.loci.core.data.learning.ConnectTasteRepository
import com.fernandocorreia.loci.core.data.learning.MemoryRepository
import com.fernandocorreia.loci.core.data.learning.TasteRepository
import com.fernandocorreia.loci.core.data.planning.ConnectLabelRepository
import com.fernandocorreia.loci.core.data.planning.ConnectTravelProfileRepository
import com.fernandocorreia.loci.core.data.planning.LabelRepository
import com.fernandocorreia.loci.core.data.planning.TravelProfileRepository
import com.fernandocorreia.loci.core.data.tasks.ConnectStandingTaskRepository
import com.fernandocorreia.loci.core.data.tasks.StandingTaskRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** How the person travels, and what the server learned about them. */
@Module
@InstallIn(SingletonComponent::class)
internal interface PersonalDataModule {
    @Binds fun travelProfiles(repository: ConnectTravelProfileRepository): TravelProfileRepository

    @Binds fun labels(repository: ConnectLabelRepository): LabelRepository

    @Binds fun taste(repository: ConnectTasteRepository): TasteRepository

    @Binds fun memory(repository: ConnectMemoryRepository): MemoryRepository

    @Binds fun standingTasks(repository: ConnectStandingTaskRepository): StandingTaskRepository
}

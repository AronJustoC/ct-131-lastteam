package dev.aron.tareo.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
object RelojModule {
    @Provides fun reloj(): Clock = Clock.systemDefaultZone()
}

package dev.aron.tareo.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.aron.tareo.ui.ReconocedorRostro
import dev.aron.tareo.ui.ReconocedorRostroFalso

@Module
@InstallIn(SingletonComponent::class)
abstract class RostroModule {
    @Binds abstract fun reconocedor(impl: ReconocedorRostroFalso): ReconocedorRostro
}

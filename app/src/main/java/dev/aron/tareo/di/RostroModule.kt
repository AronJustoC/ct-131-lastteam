package dev.aron.tareo.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.aron.tareo.rostro.DirectorioRostros
import dev.aron.tareo.rostro.ReconocedorRostroMl
import dev.aron.tareo.rostro.ServicioRostros
import dev.aron.tareo.ui.ReconocedorRostro

@Module
@InstallIn(SingletonComponent::class)
abstract class RostroModule {
    @Binds abstract fun reconocedor(impl: ServicioRostros): ReconocedorRostro

    companion object {
        @Provides fun embeddings(@ApplicationContext context: Context): dev.aron.tareo.domain.ReconocedorRostro =
            ReconocedorRostroMl(context)

        @Provides fun directorioRostros(@ApplicationContext context: Context): DirectorioRostros =
            DirectorioRostros(context.filesDir)
    }
}

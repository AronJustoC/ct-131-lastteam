package dev.aron.tareo

import android.app.Application
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import dev.aron.tareo.data.TareoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class TareoApp : Application() {
    @Inject lateinit var db: Lazy<TareoDatabase>

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEMO_MODE) {
            CoroutineScope(Dispatchers.IO).launch { DemoSeed.sembrarUnaVez(this@TareoApp, db.get()) }
        }
    }
}

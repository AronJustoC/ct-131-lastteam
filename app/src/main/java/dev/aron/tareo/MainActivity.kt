package dev.aron.tareo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import dev.aron.tareo.ui.navegacion.TareoNavHost
import dev.aron.tareo.ui.theme.TareoTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TareoTheme { TareoNavHost() } }
    }
}

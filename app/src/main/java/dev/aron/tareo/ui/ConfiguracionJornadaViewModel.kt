package dev.aron.tareo.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.aron.tareo.domain.ConfiguracionJornada
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/** Persistencia mínima en SharedPreferences (el proyecto no usa DataStore); la regla de 48 h vive en core-domain. */
@HiltViewModel
class ConfiguracionJornadaViewModel @Inject constructor(
    @ApplicationContext ctx: Context,
) : ViewModel() {
    private val prefs = ctx.getSharedPreferences("config_jornada", Context.MODE_PRIVATE)
    private val d = ConfiguracionJornada()

    private val _config = MutableStateFlow(
        ConfiguracionJornada(
            inicio = prefs.getString("inicio", d.inicio)!!,
            fin = prefs.getString("fin", d.fin)!!,
            refrigerioInicio = prefs.getString("refIni", d.refrigerioInicio)!!,
            refrigerioFin = prefs.getString("refFin", d.refrigerioFin)!!,
            sabadoInicio = prefs.getString("sabIni", d.sabadoInicio)!!,
            sabadoFin = prefs.getString("sabFin", d.sabadoFin)!!,
            toleranciaMin = prefs.getString("tol", d.toleranciaMin)!!,
        ),
    )
    val config: StateFlow<ConfiguracionJornada> = _config.asStateFlow()
    private val _guardado = MutableStateFlow(false)
    val guardado: StateFlow<Boolean> = _guardado.asStateFlow()

    fun editar(c: ConfiguracionJornada) { _config.value = c; _guardado.value = false }

    /** Guarda solo si cumple la regla; devuelve si se guardó. */
    fun guardar(): Boolean {
        val c = _config.value
        if (!c.validar().valido) return false
        prefs.edit()
            .putString("inicio", c.inicio).putString("fin", c.fin)
            .putString("refIni", c.refrigerioInicio).putString("refFin", c.refrigerioFin)
            .putString("sabIni", c.sabadoInicio).putString("sabFin", c.sabadoFin)
            .putString("tol", c.toleranciaMin).apply()
        _guardado.value = true
        return true
    }
}

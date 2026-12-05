package dev.aron.tareo.ui

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.aron.tareo.domain.Asistencia
import dev.aron.tareo.domain.AsistenciaRepositorio
import dev.aron.tareo.domain.Calculo
import dev.aron.tareo.domain.ElementoEpp
import dev.aron.tareo.domain.EppRepositorio
import dev.aron.tareo.domain.EstadoEpp
import dev.aron.tareo.BuildConfig
import dev.aron.tareo.domain.Jornada
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.domain.TipoDocumento
import dev.aron.tareo.domain.Trabajador
import dev.aron.tareo.domain.TrabajadorRepositorio
import dev.aron.tareo.domain.Validadores
import dev.aron.tareo.domain.VerificacionEpp
import dev.aron.tareo.domain.casos.Comprobante
import dev.aron.tareo.domain.casos.CrearRegistroProvisional
import dev.aron.tareo.domain.casos.GuardarVerificacionEpp
import dev.aron.tareo.domain.casos.IdentificarTrabajador
import dev.aron.tareo.domain.casos.Identificacion
import dev.aron.tareo.domain.casos.RegistrarIngreso
import dev.aron.tareo.domain.casos.RegistrarSalida
import dev.aron.tareo.domain.casos.Resultado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject

/** Evidencia pendiente para el alta provisional sin una toma previa. */
const val EVIDENCIA_PENDIENTE = "FOTO_PENDIENTE"

private const val ERROR_GENERICO = "No se pudo completar la operación. Intenta de nuevo."

private suspend fun <T> intentar(bloque: suspend () -> UiEstado<T>): UiEstado<T> =
    try { bloque() } catch (e: CancellationException) { throw e } catch (e: Exception) { UiEstado.Error(ERROR_GENERICO) }

// ---------------------------------------------------------------- Identificación

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class IdentificacionViewModel @Inject constructor(
    trabajadores: TrabajadorRepositorio,
    private val reconocedor: ReconocedorRostro,
) : ViewModel() {
    private val identificar = IdentificarTrabajador(trabajadores)

    private val _consulta = MutableStateFlow("")
    val consulta: StateFlow<String> = _consulta.asStateFlow()

    private val _seleccionado = MutableStateFlow<Trabajador?>(null)
    val seleccionado: StateFlow<Trabajador?> = _seleccionado.asStateFlow()

    /** null = aún no hay foto; lista vacía = foto sin coincidencia (o sin rostro). */
    private val _sugerencias = MutableStateFlow<List<Sugerencia>?>(null)
    val sugerencias: StateFlow<List<Sugerencia>?> = _sugerencias.asStateFlow()

    private val _analizando = MutableStateFlow(false)
    val analizando: StateFlow<Boolean> = _analizando.asStateFlow()

    private val _busquedaManual = MutableStateFlow(false)
    val busquedaManual: StateFlow<Boolean> = _busquedaManual.asStateFlow()

    val resultados: StateFlow<UiEstado<List<Trabajador>>> = _consulta
        .flatMapLatest { q -> flow { emit(UiEstado.Loading); emit(intentar { UiEstado.Success(identificar.buscar(q)) }) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiEstado.Success(emptyList()))

    fun buscar(texto: String) {
        _consulta.value = texto
        _seleccionado.value = null
    }

    fun seleccionar(t: Trabajador) { _seleccionado.value = t }

    /** Foto analizada: se muestra con sus recuadros cuando no hay coincidencia o se busca a mano. */
    private val _foto = MutableStateFlow<Bitmap?>(null)
    val foto: StateFlow<Bitmap?> = _foto.asStateFlow()

    private val _caras = MutableStateFlow<List<CaraFoto>>(emptyList())
    val caras: StateFlow<List<CaraFoto>> = _caras.asStateFlow()

    /** Cara tocada en la foto, pendiente de asignar a un trabajador. */
    private val _caraElegida = MutableStateFlow<CaraFoto?>(null)
    val caraElegida: StateFlow<CaraFoto?> = _caraElegida.asStateFlow()

    fun analizarFoto(foto: Bitmap) = viewModelScope.launch {
        _analizando.value = true
        _busquedaManual.value = false
        _foto.value = foto
        _caraElegida.value = null
        _caras.value = runCatching { reconocedor.caras(foto) }.getOrDefault(emptyList())
        _sugerencias.value = try {
            reconocedor.sugerir(foto)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList() // fallo del reconocedor = sin coincidencia, no error para el usuario
        }
        _analizando.value = false
    }

    fun elegirCara(cara: CaraFoto) { _caraElegida.value = cara }

    /** Asigna la cara elegida al trabajador y lo deja seleccionado para confirmar. */
    fun asignarCara(t: Trabajador) = viewModelScope.launch {
        val cara = _caraElegida.value
        val foto = _foto.value
        if (cara != null && foto != null) {
            runCatching { reconocedor.asignar(t.id, cara, foto) }
        }
        _caraElegida.value = null
        _seleccionado.value = t
    }

    fun activarBusquedaManual() { _busquedaManual.value = true }
}

// ---------------------------------------------------------------- Captura

data class CapturaDatos(
    val movimiento: Movimiento,
    val trabajador: Trabajador,
    val obra: String,
    val obraEditable: Boolean,
    val programada: LocalDateTime,
    val real: LocalDateTime,
    val computable: LocalDateTime,
    val tardanzaMin: Long,
    val comprobante: String,
    /** Comprobante con datos para enviar; se completa con la hora real al guardar. */
    val envio: Comprobante? = null,
    val responsable: String = "",
    val foto: Bitmap? = null,
    val fotoLista: Boolean = false,
    val guardando: Boolean = false,
    val error: String? = null,
    /** No nulo cuando el registro quedó guardado. */
    val asistenciaId: Long? = null,
)

@HiltViewModel
class CapturaViewModel @Inject constructor(
    savedState: SavedStateHandle,
    trabajadores: TrabajadorRepositorio,
    private val asistencias: AsistenciaRepositorio,
    private val reloj: Clock,
) : ViewModel() {
    private val movimiento = Movimiento.valueOf(savedState.get<String>("movimiento") ?: Movimiento.INGRESO.name)
    private val trabajadorId: Long = savedState["trabajadorId"] ?: 0L
    private val jornada = if (BuildConfig.DEMO_MODE) Jornada.NOCTURNA_B else Jornada.DIURNA
    private val identificar = IdentificarTrabajador(trabajadores)
    private val registrarIngreso = RegistrarIngreso(asistencias)
    private val registrarSalida = RegistrarSalida(asistencias)
    private var identificacion: Identificacion? = null
    private var asistenciaAbierta: Asistencia? = null
    private var prepararEvidencia: (suspend (obra: String, responsable: String) -> File)? = null

    private val _estado = MutableStateFlow<UiEstado<CapturaDatos>>(UiEstado.Loading)
    val estado: StateFlow<UiEstado<CapturaDatos>> = _estado.asStateFlow()

    init { cargar() }

    private fun cargar() = viewModelScope.launch {
        _estado.value = intentar {
            when (val r = identificar.confirmar(trabajadorId)) {
                is Resultado.Fallo -> UiEstado.Error(r.error.mensaje)
                is Resultado.Ok -> {
                    identificacion = r.valor
                    val t = r.valor.trabajador
                    val real = LocalDateTime.now(reloj)
                    val abierta = if (movimiento == Movimiento.SALIDA) asistencias.abierta(t.id) else null
                    if (movimiento == Movimiento.SALIDA && abierta == null) {
                        return@intentar UiEstado.Error("No hay un ingreso del mismo día para registrar la salida")
                    }
                    asistenciaAbierta = abierta
                    val computo = if (abierta != null) {
                        Calculo.calcular(jornada, abierta.fechaIngreso, abierta.ingresoReal, real)
                    } else {
                        val fecha = Calculo.fechaJornadaPara(jornada, real)
                        Calculo.calcular(jornada, fecha, real, LocalDateTime.of(fecha, jornada.fin))
                    }
                    val ingreso = movimiento == Movimiento.INGRESO
                    UiEstado.Success(
                        CapturaDatos(
                            movimiento, t, obra = abierta?.obra.orEmpty(), obraEditable = ingreso,
                            programada = if (ingreso) computo.programadoIngreso else computo.programadoSalida,
                            real = real,
                            computable = if (ingreso) computo.computableIngreso else computo.computableSalida,
                            tardanzaMin = computo.tardanzaMin,
                            comprobante = Comprobante.para(t).mensaje,
                            envio = Comprobante.para(t),
                        ),
                    )
                }
            }
        }
    }

    private fun editar(f: (CapturaDatos) -> CapturaDatos) =
        _estado.update { if (it is UiEstado.Success) UiEstado.Success(f(it.datos)) else it }

    fun cambiarObra(obra: String) = editar {
        if (it.obraEditable && !it.guardando) it.copy(obra = obra, error = null) else it
    }

    fun cambiarResponsable(responsable: String) = editar {
        if (!it.guardando) it.copy(responsable = responsable, error = null) else it
    }

    internal fun horaDisparo(): LocalDateTime = LocalDateTime.now(reloj).withNano(0)

    internal fun fijarCaptura(
        horaReal: LocalDateTime,
        imagen: Bitmap? = null,
        preparar: suspend (obra: String, responsable: String) -> File,
    ) {
        val datos = (_estado.value as? UiEstado.Success)?.datos ?: return
        if (datos.guardando || datos.asistenciaId != null) return
        val abierta = asistenciaAbierta
        val fecha = abierta?.fechaIngreso ?: Calculo.fechaJornadaPara(jornada, horaReal)
        val computo = Calculo.calcular(jornada, fecha, abierta?.ingresoReal ?: horaReal,
            if (abierta != null) horaReal else LocalDateTime.of(fecha, jornada.fin),
        )
        val ingreso = movimiento == Movimiento.INGRESO
        prepararEvidencia = preparar
        editar {
            it.copy(
                real = horaReal,
                programada = if (ingreso) computo.programadoIngreso else computo.programadoSalida,
                computable = if (ingreso) computo.computableIngreso else computo.computableSalida,
                tardanzaMin = computo.tardanzaMin,
                foto = imagen,
                fotoLista = true,
                error = null,
            )
        }
    }

    fun guardar() {
        val d = (_estado.value as? UiEstado.Success)?.datos ?: return
        if (d.guardando || d.asistenciaId != null) return
        if (d.movimiento == Movimiento.INGRESO) {
            Validadores.textoRequerido(d.obra)?.let { m -> editar { it.copy(error = m) }; return }
        }
        Validadores.textoRequerido(d.responsable)?.let {
            editar { it.copy(error = "Ingresa el nombre del responsable de la captura") }
            return
        }
        val preparar = prepararEvidencia
        if (preparar == null) {
            editar { it.copy(error = "Toma una foto individual antes de registrar la marca") }
            return
        }
        editar { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            val r: Resultado<Long>? = withContext(NonCancellable) {
                var archivo: File? = null
                var confirmado = false
                try {
                    val evidencia = preparar(d.obra.trim(), d.responsable.trim())
                    archivo = evidencia
                    val resultado = if (d.movimiento == Movimiento.INGRESO) {
                        when (val x = registrarIngreso(identificacion, d.obra.trim(), d.real, jornada, evidencia.name)) {
                            is Resultado.Ok -> Resultado.Ok(x.valor.asistenciaId)
                            is Resultado.Fallo -> x
                        }
                    } else {
                        when (val x = registrarSalida(identificacion, d.real, jornada, evidencia.name)) {
                            is Resultado.Ok -> Resultado.Ok(x.valor.asistenciaId)
                            is Resultado.Fallo -> x
                        }
                    }
                    confirmado = resultado is Resultado.Ok
                    resultado
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                } finally {
                    if (!confirmado) archivo?.delete()
                }
            }
            when (r) {
                is Resultado.Ok -> {
                    prepararEvidencia = null
                    val ingresoGuardado = d.movimiento == Movimiento.INGRESO
                    editar {
                        it.copy(
                            guardando = false,
                            asistenciaId = r.valor,
                            foto = null,
                            envio = Comprobante.generar(
                                d.trabajador, d.obra.trim(),
                                ingreso = if (ingresoGuardado) d.real else null,
                                salida = if (ingresoGuardado) null else d.real,
                                evidencia = "Foto registrada",
                            ),
                        )
                    }
                }
                is Resultado.Fallo -> editar { it.copy(guardando = false, error = r.error.mensaje) }
                null -> editar { it.copy(guardando = false, error = ERROR_GENERICO) }
            }
        }
    }
}

// ---------------------------------------------------------------- Registro provisional

data class ProvisionalDatos(
    val tipo: TipoDocumento = TipoDocumento.DNI,
    val documento: String = "",
    val nombres: String = "",
    val obra: String = "",
    val guardando: Boolean = false,
    val error: String? = null,
    val asistenciaId: Long? = null,
)

@HiltViewModel
class ProvisionalViewModel @Inject constructor(
    trabajadores: TrabajadorRepositorio,
    asistencias: AsistenciaRepositorio,
    private val reloj: Clock,
) : ViewModel() {
    private val crear = CrearRegistroProvisional(trabajadores, RegistrarIngreso(asistencias))

    private val _estado = MutableStateFlow<UiEstado<ProvisionalDatos>>(UiEstado.Success(ProvisionalDatos()))
    val estado: StateFlow<UiEstado<ProvisionalDatos>> = _estado.asStateFlow()

    fun editar(f: (ProvisionalDatos) -> ProvisionalDatos) =
        _estado.update { if (it is UiEstado.Success) UiEstado.Success(f(it.datos).copy(error = null)) else it }

    fun guardar() {
        val d = (_estado.value as? UiEstado.Success)?.datos ?: return
        if (d.guardando || d.asistenciaId != null) return
        Validadores.textoRequerido(d.obra)?.let { m -> _estado.value = UiEstado.Success(d.copy(error = m)); return }
        _estado.value = UiEstado.Success(d.copy(guardando = true, error = null))
        viewModelScope.launch {
            val nuevo = try {
                val jornada = if (BuildConfig.DEMO_MODE) Jornada.NOCTURNA_B else Jornada.DIURNA
                when (val r = crear(
                    d.tipo, d.documento, d.obra.trim(), LocalDateTime.now(reloj),
                    d.nombres, jornada, EVIDENCIA_PENDIENTE,
                )) {
                    is Resultado.Ok -> d.copy(guardando = false, asistenciaId = r.valor.ingreso.asistenciaId)
                    is Resultado.Fallo -> d.copy(guardando = false, error = r.error.mensaje)
                }
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                d.copy(guardando = false, error = ERROR_GENERICO)
            }
            _estado.value = UiEstado.Success(nuevo)
        }
    }
}

// ---------------------------------------------------------------- EPP

data class EppDatos(
    val trabajador: Trabajador?,
    val estados: Map<ElementoEpp, EstadoEpp>,
    val guardando: Boolean = false,
    val error: String? = null,
    val guardado: Boolean = false,
)

@HiltViewModel
class EppViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val trabajadores: TrabajadorRepositorio,
    private val asistencias: AsistenciaRepositorio,
    private val epp: EppRepositorio,
) : ViewModel() {
    private val asistenciaId: Long = savedState["asistenciaId"] ?: 0L
    private val guardarEpp = GuardarVerificacionEpp(asistencias, epp)

    private val _estado = MutableStateFlow<UiEstado<EppDatos>>(UiEstado.Loading)
    val estado: StateFlow<UiEstado<EppDatos>> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            _estado.value = intentar {
                val a = asistencias.obtener(asistenciaId) ?: return@intentar UiEstado.Error("Asistencia no encontrada")
                val previos = epp.porAsistencia(asistenciaId).associate { it.elemento to it.estado }
                // Sin detección automática en esta fase: todo arranca pendiente de verificación manual.
                val estados = ElementoEpp.entries.associateWith { previos[it] ?: EstadoEpp.PENDIENTE_MANUAL }
                UiEstado.Success(EppDatos(trabajadores.obtener(a.trabajadorId), estados))
            }
        }
    }

    private fun editar(f: (EppDatos) -> EppDatos) =
        _estado.update { if (it is UiEstado.Success) UiEstado.Success(f(it.datos)) else it }

    fun elegir(elemento: ElementoEpp, estado: EstadoEpp) =
        editar { it.copy(estados = it.estados + (elemento to estado), error = null) }

    fun guardar() {
        val d = (_estado.value as? UiEstado.Success)?.datos ?: return
        if (d.guardando || d.guardado) return
        editar { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            val lista = d.estados.map { (e, s) -> VerificacionEpp(asistenciaId, e, s) }
            try {
                when (val r = guardarEpp(asistenciaId, lista)) {
                    is Resultado.Ok -> editar { it.copy(guardando = false, guardado = true) }
                    is Resultado.Fallo -> editar { it.copy(guardando = false, error = r.error.mensaje) }
                }
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                editar { it.copy(guardando = false, error = ERROR_GENERICO) }
            }
        }
    }
}

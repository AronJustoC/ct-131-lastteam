package dev.aron.tareo.ui.navegacion

import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.currentBackStackEntryAsState
import dev.aron.tareo.ui.theme.NavyPrimary
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.ui.AlertasViewModel
import dev.aron.tareo.ui.ExcepcionesViewModel
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.pantallas.CambioAlertaUi
import dev.aron.tareo.ui.pantallas.EstadoInterpretacionUi
import dev.aron.tareo.ui.pantallas.FilaAlertaUi
import dev.aron.tareo.ui.pantallas.InterpretacionExcepcionUi
import dev.aron.tareo.ui.pantallas.PanelAlertasScreen
import dev.aron.tareo.ui.pantallas.PantallaBase
import dev.aron.tareo.ui.pantallas.RegistroExcepcionesScreen
import dev.aron.tareo.ui.pantallas.ReporteDisconformidadScreen
import dev.aron.tareo.ui.pantallas.RevisionIncidenciaScreen
import dev.aron.tareo.ui.pantallas.CapturaScreen
import dev.aron.tareo.ui.pantallas.EppScreen
import dev.aron.tareo.ui.pantallas.IdentificacionScreen
import dev.aron.tareo.ui.pantallas.RegistroProvisionalScreen
import dev.aron.tareo.ui.pantallas.CierreScreen
import dev.aron.tareo.ui.pantallas.ConfiguracionJornadaScreen
import dev.aron.tareo.ui.pantallas.ConsolidadoScreen
import dev.aron.tareo.ui.pantallas.InformacionLaboralScreen
import dev.aron.tareo.ui.pantallas.InicioScreen
import dev.aron.tareo.ui.pantallas.RegistroPersonalScreen

@Composable
fun TareoNavHost() {
    val nav = rememberNavController()
    val vm: TareoViewModel = hiltViewModel()
    val alertasVm: AlertasViewModel = hiltViewModel()
    val excepcionesVm: ExcepcionesViewModel = hiltViewModel()
    val volver: () -> Unit = { nav.popBackStack() }

    val ruta = nav.currentBackStackEntryAsState().value?.destination?.route
    // Solo en secciones raíz: los pasos de flujo ya tienen su CTA fijo abajo y no deben apilarse con la barra.
    val barra = ruta == "inicio" || ruta == "registroPersonal" || ruta == "cierre"
    val ctx = LocalContext.current
    // Reducción de movimiento: si el usuario puso la escala de animaciones en 0, sin transición.
    val animar = Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    val entra = if (animar) fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 10 } else EnterTransition.None
    val sale = if (animar) fadeOut(tween(150)) else ExitTransition.None

    Column(Modifier.fillMaxSize().background(NavyPrimary)) {
    Box(Modifier.weight(1f).then(if (barra) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)) {
    NavHost(
        navController = nav, startDestination = "inicio",
        enterTransition = { entra }, exitTransition = { sale },
        popEnterTransition = { entra }, popExitTransition = { sale },
    ) {
        composable("inicio") {
            InicioScreen(
                vm = vm,
                onRegistro = { nav.navigate("registroPersonal") },
                onCapturar = { nav.navigate("identificacion/${it.name}") },
                onCierre = { nav.navigate("cierre") },
                onConfiguracion = { nav.navigate("configuracion") },
                onAlertas = {
                    alertasVm.limpiarError()
                    nav.navigate("alertas")
                },
                onExcepciones = {
                    excepcionesVm.seleccionarFecha(vm.hoy)
                    nav.navigate("excepciones")
                },
            )
        }
        composable("configuracion") { ConfiguracionJornadaScreen(onVolver = volver) }
        composable("registroPersonal") {
            RegistroPersonalScreen(
                vm = vm,
                onVolver = volver,
                onGuardado = { id ->
                    nav.navigate("informacionLaboral/$id") { popUpTo("registroPersonal") { inclusive = true } }
                },
            )
        }
        composable(
            "informacionLaboral/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entrada ->
            InformacionLaboralScreen(
                vm = vm,
                trabajadorId = entrada.arguments?.getLong("id") ?: 0L,
                onVolver = volver,
                onGuardado = { nav.popBackStack("inicio", inclusive = false) },
            )
        }
        composable(
            "identificacion/{movimiento}",
            arguments = listOf(navArgument("movimiento") { type = NavType.StringType }),
        ) { entrada ->
            val mov = Movimiento.valueOf(entrada.arguments?.getString("movimiento") ?: Movimiento.INGRESO.name)
            IdentificacionScreen(
                movimiento = mov,
                onVolver = volver,
                onConfirmar = { id -> nav.navigate("capturar/${mov.name}/$id") },
                onProvisional = { nav.navigate("provisional") },
            )
        }
        composable(
            "capturar/{movimiento}/{trabajadorId}",
            arguments = listOf(
                navArgument("movimiento") { type = NavType.StringType },
                navArgument("trabajadorId") { type = NavType.LongType },
            ),
        ) { entrada ->
            val mov = Movimiento.valueOf(entrada.arguments?.getString("movimiento") ?: Movimiento.INGRESO.name)
            CapturaScreen(
                movimiento = mov,
                onVolver = volver,
                onGuardado = { asistenciaId ->
                    if (mov == Movimiento.INGRESO) irAEpp(nav, asistenciaId) else nav.popBackStack("inicio", inclusive = false)
                },
            )
        }
        composable("provisional") {
            RegistroProvisionalScreen(onVolver = volver, onGuardado = { irAEpp(nav, it) })
        }
        composable(
            "epp/{asistenciaId}",
            arguments = listOf(navArgument("asistenciaId") { type = NavType.LongType }),
        ) {
            EppScreen(onVolver = volver, onGuardado = { nav.popBackStack("inicio", inclusive = false) })
        }
        composable("cierre") {
            CierreScreen(
                vm = vm,
                onReportar = { id ->
                    alertasVm.limpiarError()
                    nav.navigate("reportar/$id")
                },
                onConsolidado = { nav.navigate("consolidado") },
                onVolver = volver,
            )
        }
        composable("consolidado") { ConsolidadoScreen(vm = vm, onVolver = volver) }
        composable(
            "reportar/{asistenciaId}",
            arguments = listOf(navArgument("asistenciaId") { type = NavType.LongType }),
        ) { entrada ->
            val asistenciaId = entrada.arguments?.getLong("asistenciaId")
            val filas by vm.cierre.collectAsState()
            val error by alertasVm.error.collectAsState()
            val fila = filas.firstOrNull { it.asistencia.id == asistenciaId }
            if (fila == null) {
                PantallaBase("Vista del trabajador", "Reportar disconformidad", volver) {
                    Text("La asistencia aún no está disponible.")
                }
            } else {
                val fecha = fila.asistencia.salidaReal?.toLocalDate() ?: fila.asistencia.fechaIngreso
                ReporteDisconformidadScreen(
                    registro = "${fila.trabajador.nombres} ${fila.trabajador.apellidos} · $fecha · ${fila.asistencia.obra}",
                    onEnviar = { motivo, comentario ->
                        alertasVm.reportar(fila.asistencia.id, motivo, comentario, volver)
                    },
                    onVolver = volver,
                    mensajeError = error,
                )
            }
        }
        composable("excepciones") {
            val excepciones by excepcionesVm.excepciones.collectAsState()
            val error by excepcionesVm.error.collectAsState()
            RegistroExcepcionesScreen(
                interpretaciones = excepciones.map {
                    InterpretacionExcepcionUi(
                        it.id, it.persona, it.interpretacion.orEmpty(),
                        if (it.estado == "APLICADA") EstadoInterpretacionUi.CONFIRMADA
                        else EstadoInterpretacionUi.valueOf(it.estado),
                    )
                },
                onInterpretar = excepcionesVm::interpretar,
                onConfirmar = excepcionesVm::confirmar,
                onDescartar = excepcionesVm::descartar,
                onVolver = volver,
                mensajeError = error,
            )
        }
        composable("alertas") {
            val alertas by alertasVm.alertas.collectAsState()
            val error by alertasVm.error.collectAsState()
            PanelAlertasScreen(
                alertas = alertas.map { alerta ->
                    FilaAlertaUi(
                        alerta.id, alerta.persona, alerta.motivo, alerta.comentario, alerta.fecha, alerta.estado,
                        alerta.historial.map { CambioAlertaUi(it.anterior, it.nuevo, it.responsable, it.fecha) },
                    )
                },
                onCambiarEstado = alertasVm::cambiarEstado,
                onVolver = volver,
                mensajeError = error,
                onRevisar = { nav.navigate("revisionIncidencia/$it") },
            )
        }
        composable(
            "revisionIncidencia/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entrada ->
            val id = entrada.arguments?.getLong("id")
            val alertas by alertasVm.alertas.collectAsState()
            val error by alertasVm.error.collectAsState()
            RevisionIncidenciaScreen(
                alerta = alertas.firstOrNull { it.id == id }?.let { a ->
                    FilaAlertaUi(
                        a.id, a.persona, a.motivo, a.comentario, a.fecha, a.estado,
                        a.historial.map { CambioAlertaUi(it.anterior, it.nuevo, it.responsable, it.fecha) },
                    )
                },
                onGuardar = { estado, resp -> id?.let { alertasVm.cambiarEstado(it, estado, resp) }; volver() },
                onVolver = volver,
                mensajeError = error,
            )
        }
    }
    }
    if (barra) BarraTareo(ruta) { destino ->
        nav.navigate(destino) { popUpTo("inicio"); launchSingleTop = true }
    }
    }
}

private fun irAEpp(nav: androidx.navigation.NavController, asistenciaId: Long) =
    nav.navigate("epp/$asistenciaId") { popUpTo("inicio") }

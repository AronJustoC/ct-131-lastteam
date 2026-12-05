package dev.aron.tareo.ui.navegacion

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.pantallas.CapturaScreen
import dev.aron.tareo.ui.pantallas.EppScreen
import dev.aron.tareo.ui.pantallas.IdentificacionScreen
import dev.aron.tareo.ui.pantallas.RegistroProvisionalScreen
import dev.aron.tareo.ui.pantallas.CierreScreen
import dev.aron.tareo.ui.pantallas.InformacionLaboralScreen
import dev.aron.tareo.ui.pantallas.InicioScreen
import dev.aron.tareo.ui.pantallas.RegistroPersonalScreen

@Composable
fun TareoNavHost() {
    val nav = rememberNavController()
    val vm: TareoViewModel = hiltViewModel()
    val volver: () -> Unit = { nav.popBackStack() }

    NavHost(navController = nav, startDestination = "inicio") {
        composable("inicio") {
            InicioScreen(
                vm = vm,
                onRegistro = { nav.navigate("registroPersonal") },
                onCapturar = { nav.navigate("identificacion/${it.name}") },
                onCierre = { nav.navigate("cierre") },
            )
        }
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
        composable("cierre") { CierreScreen(vm = vm, onVolver = volver) }
    }
}

private fun irAEpp(nav: androidx.navigation.NavController, asistenciaId: Long) =
    nav.navigate("epp/$asistenciaId") { popUpTo("inicio") }

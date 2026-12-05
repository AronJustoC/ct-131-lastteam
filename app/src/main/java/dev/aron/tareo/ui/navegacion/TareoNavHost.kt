package dev.aron.tareo.ui.navegacion

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.aron.tareo.domain.Movimiento
import dev.aron.tareo.ui.TareoViewModel
import dev.aron.tareo.ui.pantallas.CapturarAsistenciaScreen
import dev.aron.tareo.ui.pantallas.CierreScreen
import dev.aron.tareo.ui.pantallas.InformacionLaboralScreen
import dev.aron.tareo.ui.pantallas.InicioScreen
import dev.aron.tareo.ui.pantallas.RegistroPersonalScreen

@Composable
fun TareoNavHost() {
    val nav = rememberNavController()
    val vm: TareoViewModel = viewModel(factory = TareoViewModel.Factory)
    val volver: () -> Unit = { nav.popBackStack() }

    NavHost(navController = nav, startDestination = "inicio") {
        composable("inicio") {
            InicioScreen(
                vm = vm,
                onRegistro = { nav.navigate("registroPersonal") },
                onCapturar = { nav.navigate("capturar/${it.name}") },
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
            "capturar/{movimiento}",
            arguments = listOf(navArgument("movimiento") { type = NavType.StringType }),
        ) { entrada ->
            val mov = Movimiento.valueOf(entrada.arguments?.getString("movimiento") ?: Movimiento.INGRESO.name)
            CapturarAsistenciaScreen(vm = vm, movimiento = mov, onVolver = volver)
        }
        composable("cierre") { CierreScreen(vm = vm, onVolver = volver) }
    }
}

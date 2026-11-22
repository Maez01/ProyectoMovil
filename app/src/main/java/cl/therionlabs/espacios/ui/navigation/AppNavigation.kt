package cl.therionlabs.espacios.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.therionlabs.espacios.di.AppContainer
import cl.therionlabs.espacios.domain.Rol
import cl.therionlabs.espacios.ui.admin.AdminHome
import cl.therionlabs.espacios.ui.coordinador.CoordinadorHome
import cl.therionlabs.espacios.ui.coordinador.SolicitudesCoordinador
import cl.therionlabs.espacios.ui.login.LoginScreen
import cl.therionlabs.espacios.ui.login.LoginViewModel
import cl.therionlabs.espacios.ui.relator.RelatorHome
import cl.therionlabs.espacios.notificaciones.Notificaciones

object Rutas {
    const val LOGIN = "login"
    const val ADMIN = "admin"
    const val COORDINADOR = "coordinador"
    const val RELATOR = "relator"
}

private fun rutaPorRol(rol: Rol): String = when (rol) {
    Rol.ADMINISTRADOR -> Rutas.ADMIN
    Rol.COORDINADOR -> Rutas.COORDINADOR
    Rol.RELATOR -> Rutas.RELATOR
}

@Composable
fun AppNavigation(container: AppContainer) {
    val navController = rememberNavController()
    val usuario by container.usuarioRepository.usuarioActual.collectAsStateWithLifecycle()

    val cerrarSesion: () -> Unit = {
        usuario?.let { Notificaciones.desuscribir(it.id) }
        container.usuarioRepository.cerrarSesion()
        navController.navigate(Rutas.LOGIN) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Rutas.LOGIN,
        enterTransition = {
            fadeIn(animationSpec = tween(300)) +
                    slideInHorizontally(animationSpec = tween(300), initialOffsetX = { it / 4 })
        },
        exitTransition = { fadeOut(animationSpec = tween(300)) },
    ) {
        composable(Rutas.LOGIN) {
            val vm: LoginViewModel = viewModel(factory = LoginViewModel.factory(container.usuarioRepository))
            val estado by vm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(estado.usuario) {
                estado.usuario?.let { usuarioLogeado ->
                    Notificaciones.suscribir(usuarioLogeado.id, usuarioLogeado.rol)
                    navController.navigate(rutaPorRol(usuarioLogeado.rol)) {
                        popUpTo(Rutas.LOGIN) { inclusive = true }
                    }
                    vm.navegacionRealizada()
                }
            }

            LoginScreen(
                errorCorreo = estado.errorCorreo,
                errorContrasena = estado.errorContrasena,
                mensajeError = estado.mensajeError,
                cargando = estado.cargando,
                onIngresar = vm::ingresar,
                onCorreoCambiado = vm::correoCambiado,
                onContrasenaCambiada = vm::contrasenaCambiada,
            )
        }

        composable(Rutas.ADMIN) {
            val admin = usuario ?: return@composable
            AdminHome(
                admin = admin,
                solicitudRepo = container.solicitudRepository,
                onCerrarSesion = cerrarSesion,
                gestionRepo = container.gestionSolicitudesRepository,
                contenidoSolicitudes = { SolicitudesCoordinador(repo = container.gestionSolicitudesRepository) },
            )
        }

        composable(Rutas.COORDINADOR) {
            val coordinador = usuario ?: return@composable
            CoordinadorHome(
                coordinador = coordinador,
                solicitudRepo = container.solicitudRepository,
                espacioRepo = container.espacioRepository,
                gestionRepo = container.gestionSolicitudesRepository,
                onCerrarSesion = cerrarSesion,
            )
        }

        composable(Rutas.RELATOR) {
            val relator = usuario ?: return@composable
            RelatorHome(
                relator = relator,
                solicitudRepo = container.solicitudRepository,
                relatorRepo = container.relatorRepository,
                onCerrarSesion = cerrarSesion,
            )
        }
    }
}
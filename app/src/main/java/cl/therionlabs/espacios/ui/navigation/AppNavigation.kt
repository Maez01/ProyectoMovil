package cl.therionlabs.espacios.ui.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.therionlabs.espacios.data.repository.Resultado
import cl.therionlabs.espacios.data.repository.SolicitudRepository
import cl.therionlabs.espacios.di.AppContainer
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.Rol
import cl.therionlabs.espacios.ui.coordinador.RechazoUiState
import cl.therionlabs.espacios.ui.coordinador.SolicitudItem
import cl.therionlabs.espacios.ui.coordinador.SolicitudesScreen
import cl.therionlabs.espacios.ui.login.LoginScreen
import cl.therionlabs.espacios.ui.login.LoginViewModel
import cl.therionlabs.espacios.ui.relator.BuscarEspaciosScreen
import cl.therionlabs.espacios.ui.relator.DisponibilidadScreen
import cl.therionlabs.espacios.ui.relator.RelatorViewModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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
            )
        }


        composable(Rutas.COORDINADOR) {
            val gestorId = usuario?.id ?: return@composable
            Coordinador(repo = container.solicitudRepository, gestorId = gestorId)
        }

        composable(Rutas.RELATOR) {
            val relatorId = usuario?.id ?: return@composable
            val vm: RelatorViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        RelatorViewModel(container.solicitudRepository, container.relatorRepository, relatorId)
                    }
                }
            )
            PantallaRelator(vm)
        }
    }
}


@Composable
private fun PantallaRelator(vm: RelatorViewModel) {
    val busqueda by vm.busqueda.collectAsStateWithLifecycle()
    val zonas by vm.zonas.collectAsStateWithLifecycle()
    val disponibilidad by vm.disponibilidad.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()
    var verDisponibilidad by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(mensaje) {
        mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.mensajeMostrado()
        }
    }

    if (verDisponibilidad) {
        BackHandler { verDisponibilidad = false }
        DisponibilidadScreen(estado = disponibilidad, onMoverDia = vm::moverDia)
    } else {
        BuscarEspaciosScreen(
            estado = busqueda,
            zonas = zonas,
            onCambiarFecha = vm::cambiarFecha,
            onCambiarModulo = vm::cambiarModulo,
            onCambiarHoras = vm::cambiarHoras,
            onCambiarCapacidad = vm::cambiarCapacidad,
            onCambiarZona = vm::cambiarZona,
            onAlternarEquipo = vm::alternarEquipo,
            onBuscar = vm::buscar,
            onVerDisponibilidad = { espacio ->
                vm.abrirDisponibilidad(espacio)
                verDisponibilidad = true
            },
            onSolicitar = { espacio ->
                vm.prepararSolicitud(espacio)
                Toast.makeText(context, "Formulario de solicitud aún no conectado", Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun Coordinador(repo: SolicitudRepository, gestorId: Long) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var filtro by rememberSaveable { mutableStateOf(EstadoSolicitud.PENDIENTE) }
    var rechazo by remember { mutableStateOf<RechazoUiState?>(null) }

    val flujo = remember(filtro) {
        if (filtro == EstadoSolicitud.PENDIENTE) {
            repo.observarPendientesConCoincidencias().map { lista -> lista.map { (detalle, n) -> SolicitudItem(detalle, n) } }
        } else {
            repo.observarPorEstado(filtro).map { lista -> lista.map { SolicitudItem(it, 0) } }
        }
    }
    val items by flujo.collectAsStateWithLifecycle(initialValue = emptyList())

    SolicitudesScreen(
        items = items,
        filtro = filtro,
        onCambiarFiltro = { filtro = it },
        onConfirmar = { item ->
            scope.launch {
                val texto = when (val r = repo.confirmar(item.detalle.solicitud.id, gestorId)) {
                    is Resultado.Exito ->
                        if (r.enConflicto.isEmpty()) "Solicitud confirmada"
                        else "Confirmada. ${r.enConflicto.size} solicitud(es) quedaron en conflicto"
                    is Resultado.Error -> r.mensaje
                }
                Toast.makeText(context, texto, Toast.LENGTH_SHORT).show()
            }
        },
        onRechazar = { item -> rechazo = RechazoUiState(item) },
        dialogoRechazo = rechazo,
        onMotivoChange = { texto -> rechazo = rechazo?.copy(motivo = texto, error = null) },
        onEnviarRechazo = {
            val actual = rechazo
            if (actual != null) {
                scope.launch {
                    when (val r = repo.rechazar(actual.item.detalle.solicitud.id, gestorId, actual.motivo)) {
                        is Resultado.Exito -> rechazo = null
                        is Resultado.Error -> rechazo = actual.copy(error = r.mensaje)
                    }
                }
            }
        },
        onCancelarRechazo = { rechazo = null },
    )
}
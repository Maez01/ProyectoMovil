package cl.therionlabs.espacios.ui.relator

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.data.repository.RelatorRepository
import cl.therionlabs.espacios.data.repository.SolicitudRepository

// Rutas internas de la vista Relator
object RutasRelator {
    const val INICIO = "relator/inicio"
    const val BUSCAR = "relator/buscar"
    const val DISPONIBILIDAD = "relator/disponibilidad"
    const val NUEVA = "relator/nueva"
    const val MIS = "relator/mis"
}

// Pestañas de la barra inferior
private data class Pestana(val ruta: String, val titulo: String, val icono: ImageVector)

private val pestanas = listOf(
    Pestana(RutasRelator.INICIO, "Inicio", Icons.Filled.Home),
    Pestana(RutasRelator.BUSCAR, "Buscar", Icons.Filled.Search),
    Pestana(RutasRelator.MIS, "Mis solicitudes", Icons.AutoMirrored.Filled.List),
)

// Título de la barra superior según la pantalla actual
private fun tituloDe(ruta: String?): String = when (ruta) {
    RutasRelator.BUSCAR -> "Buscar espacio"
    RutasRelator.DISPONIBILIDAD -> "Disponibilidad"
    RutasRelator.NUEVA -> "Nueva solicitud"
    RutasRelator.MIS -> "Mis solicitudes"
    else -> "Inicio"
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelatorHome(
    relator: UsuarioEntity,
    solicitudRepo: SolicitudRepository,
    relatorRepo: RelatorRepository,
    onCerrarSesion: () -> Unit,
) {
    val vm: RelatorViewModel = viewModel(
        factory = RelatorViewModel.factory(solicitudRepo, relatorRepo, relator.id)
    )
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }

    val mensaje by vm.mensaje.collectAsStateWithLifecycle()
    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbar.showSnackbar(it)
            vm.mensajeMostrado()
        }
    }

    val rutaActual = nav.currentBackStackEntryAsState().value?.destination?.route
    val esSecundaria = rutaActual == RutasRelator.DISPONIBILIDAD || rutaActual == RutasRelator.NUEVA

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tituloDe(rutaActual), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (esSecundaria) {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onCerrarSesion) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                pestanas.forEach { pestana ->
                    val seleccionada = rutaActual == pestana.ruta ||
                            (esSecundaria && pestana.ruta == RutasRelator.BUSCAR)
                    NavigationBarItem(
                        selected = seleccionada,
                        onClick = {
                            nav.navigate(pestana.ruta) {
                                popUpTo(RutasRelator.INICIO)
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(pestana.icono, contentDescription = null) },
                        label = { Text(pestana.titulo) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = RutasRelator.INICIO,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 4 } },
            exitTransition = { fadeOut(tween(200)) },
        ) {
            composable(RutasRelator.INICIO) {
                val lista by vm.misSolicitudes.collectAsStateWithLifecycle()
                InicioRelatorScreen(
                    nombre = relator.nombre,
                    lista = lista,
                    onBuscar = { nav.navigate(RutasRelator.BUSCAR) },
                    onMisSolicitudes = { nav.navigate(RutasRelator.MIS) },
                )
            }

            composable(RutasRelator.BUSCAR) {
                val estado by vm.busqueda.collectAsStateWithLifecycle()
                val zonas by vm.zonas.collectAsStateWithLifecycle()
                BuscarEspaciosScreen(
                    estado = estado,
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
                        nav.navigate(RutasRelator.DISPONIBILIDAD)
                    },
                    onSolicitar = { espacio ->
                        vm.prepararSolicitud(espacio)
                        nav.navigate(RutasRelator.NUEVA)
                    },
                )
            }

            composable(RutasRelator.DISPONIBILIDAD) {
                val estado by vm.disponibilidad.collectAsStateWithLifecycle()
                DisponibilidadScreen(estado = estado, onMoverDia = vm::moverDia)
            }

            composable(RutasRelator.NUEVA) {
                val form by vm.formulario.collectAsStateWithLifecycle()
                val busqueda by vm.busqueda.collectAsStateWithLifecycle()
                NuevaSolicitudScreen(
                    form = form,
                    fecha = busqueda.fecha,
                    horarioTexto = busqueda.horarioTexto,
                    horas = busqueda.horas,
                    onCambiarActividad = vm::cambiarActividad,
                    onEnviar = vm::enviarSolicitud,
                    onVerMisSolicitudes = {
                        nav.navigate(RutasRelator.MIS) { popUpTo(RutasRelator.INICIO) }
                    },
                )
            }

            composable(RutasRelator.MIS) {
                val lista by vm.misSolicitudes.collectAsStateWithLifecycle()
                MisSolicitudesScreen(
                    lista = lista,
                    puedeAbrirCamaraUso = vm::puedeAbrirCamaraUso,
                    onFotoInicialTomada = vm::fotoInicialTomada,
                    onFotoFinalTomada = vm::fotoFinalTomada,
                    onCancelar = vm::cancelar,
                    onMensaje = vm::mostrarMensaje,
                    cargarFoto = vm::descargarFoto,
                )
            }
        }
    }
}
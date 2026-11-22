package cl.therionlabs.espacios.ui.coordinador

import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.data.repository.EspacioRepository
import cl.therionlabs.espacios.data.repository.SolicitudRepository
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.ui.calendario.CalendarioSemanalScreen
import cl.therionlabs.espacios.ui.calendario.CalendarioViewModel

// Rutas internas de la vista Coordinador
object RutasCoordinador {
    const val SOLICITUDES = "coordinador/solicitudes"
    const val CATALOGO = "coordinador/catalogo"
    const val CALENDARIO = "coordinador/calendario"
    const val FORMULARIO = "coordinador/formulario"
    const val ARG_ESPACIO = "espacioId"

    // Argumento opcional: sin id = nuevo espacio, con id = editar
    const val FORMULARIO_CON_ARG = "$FORMULARIO?$ARG_ESPACIO={$ARG_ESPACIO}"

    fun editarEspacio(id: Long) = "$FORMULARIO?$ARG_ESPACIO=$id"
}

private data class PestanaCoordinador(val ruta: String, val titulo: String, val icono: ImageVector)

private val pestanasCoordinador = listOf(
    PestanaCoordinador(RutasCoordinador.SOLICITUDES, "Solicitudes", Icons.AutoMirrored.Filled.List),
    PestanaCoordinador(RutasCoordinador.CATALOGO, "Catálogo", Icons.Filled.Place),
    PestanaCoordinador(RutasCoordinador.CALENDARIO, "Calendario", Icons.Filled.DateRange),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoordinadorHome(
    coordinador: UsuarioEntity,
    solicitudRepo: SolicitudRepository,
    espacioRepo: EspacioRepository,
    gestionRepo: GestionSolicitudesRepository,
    onCerrarSesion: () -> Unit,
) {
    val nav = rememberNavController()
    val rutaActual = nav.currentBackStackEntryAsState().value?.destination?.route
    val enFormulario = rutaActual?.startsWith(RutasCoordinador.FORMULARIO) == true

    val irA: (String) -> Unit = { ruta ->
        nav.navigate(ruta) {
            popUpTo(RutasCoordinador.SOLICITUDES)
            launchSingleTop = true
        }
    }

    Scaffold(
        // Las pantallas internas tienen su propio Scaffold y manejan la barra de estado
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            // Solo el calendario no trae barra superior propia
            if (rutaActual == RutasCoordinador.CALENDARIO) {
                TopAppBar(
                    title = { Text("Calendario semanal", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = onCerrarSesion) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        },
        bottomBar = {
            if (!enFormulario) {
                NavigationBar {
                    pestanasCoordinador.forEach { pestana ->
                        NavigationBarItem(
                            selected = rutaActual == pestana.ruta,
                            onClick = { irA(pestana.ruta) },
                            icon = { Icon(pestana.icono, contentDescription = null) },
                            label = { Text(pestana.titulo) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = RutasCoordinador.SOLICITUDES,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = { fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 4 } },
            exitTransition = { fadeOut(tween(200)) },
        ) {
            composable(RutasCoordinador.SOLICITUDES) {
                SolicitudesCoordinador(
                    repo = gestionRepo,
                    onCerrarSesion = onCerrarSesion,
                )
            }

            composable(RutasCoordinador.CATALOGO) {
                val vm: CatalogoViewModel = viewModel(factory = CatalogoViewModel.factory(espacioRepo))
                val espacios by vm.espacios.collectAsState()
                val busqueda by vm.busqueda.collectAsState()
                val mensaje by vm.mensaje.collectAsState()
                val error by vm.error.collectAsState()
                MostrarToast(mensaje, vm::mensajeMostrado)
                CatalogoScreen(
                    espacios = espacios,
                    busqueda = busqueda,
                    onBusquedaChange = vm::cambiarBusqueda,
                    onAgregar = { nav.navigate(RutasCoordinador.FORMULARIO) },
                    onEditar = { espacio -> nav.navigate(RutasCoordinador.editarEspacio(espacio.id)) },
                    onCambiarActivo = vm::cambiarActivo,
                    onCerrarSesion = onCerrarSesion,
                    error = error,
                    onReintentar = vm::reintentar,
                )
            }

            composable(
                route = RutasCoordinador.FORMULARIO_CON_ARG,
                arguments = listOf(
                    navArgument(RutasCoordinador.ARG_ESPACIO) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                ),
            ) { entrada ->
                val id = entrada.arguments?.getLong(RutasCoordinador.ARG_ESPACIO) ?: -1L
                val vm: FormularioEspacioViewModel = viewModel(
                    factory = FormularioEspacioViewModel.factory(espacioRepo, id.takeIf { it > 0 })
                )
                val estado by vm.estado.collectAsState()
                val guardado by vm.guardado.collectAsState()
                val mensaje by vm.mensaje.collectAsState()

                // Primero el Toast ("Espacio creado"...) y después vuelve al catálogo
                MostrarToast(mensaje, vm::mensajeMostrado)
                LaunchedEffect(guardado) {
                    if (guardado) nav.popBackStack()
                }

                FormularioEspacioScreen(
                    estado = estado,
                    onCodigoChange = vm::cambiarCodigo,
                    onZonaChange = vm::cambiarZona,
                    onCapacidadChange = vm::cambiarCapacidad,
                    onComputadoresChange = vm::cambiarComputadores,
                    onProyectorChange = vm::cambiarProyector,
                    onClimatizacionChange = vm::cambiarClimatizacion,
                    onGuardar = vm::guardar,
                    onVolver = { nav.popBackStack() },
                )
            }

            composable(RutasCoordinador.CALENDARIO) {
                val vm: CalendarioViewModel = viewModel(factory = CalendarioViewModel.factory(solicitudRepo))
                val estado by vm.estado.collectAsStateWithLifecycle()
                CalendarioSemanalScreen(
                    estado = estado,
                    onAnterior = vm::semanaAnterior,
                    onSiguiente = vm::semanaSiguiente,
                    onHoy = vm::irAHoy,
                )
            }
        }
    }
}

// Pantalla de solicitudes conectada a su ViewModel.
// Es pública porque el Administrador también la usa en su pestaña "Solicitudes".
@Composable
fun SolicitudesCoordinador(
    repo: GestionSolicitudesRepository,
    onCerrarSesion: (() -> Unit)? = null,
) {
    val vm: SolicitudesViewModel = viewModel(factory = SolicitudesViewModel.factory(repo))
    val items by vm.items.collectAsState()
    val filtro by vm.filtro.collectAsState()
    val rechazo by vm.rechazo.collectAsState()
    val conflicto by vm.conflicto.collectAsState()
    val cancelacion by vm.cancelacion.collectAsState()
    val mensaje by vm.mensaje.collectAsState()

    MostrarToast(mensaje, vm::mensajeMostrado)

    SolicitudesScreen(
        items = items,
        filtro = filtro,
        onCambiarFiltro = vm::cambiarFiltro,
        onConfirmar = vm::confirmar,
        onRechazar = vm::abrirRechazo,
        dialogoRechazo = rechazo,
        onMotivoChange = vm::cambiarMotivo,
        onEnviarRechazo = vm::enviarRechazo,
        onCancelarRechazo = vm::cancelarRechazo,
        avisoConflicto = conflicto,
        onRechazarConflictos = { vm.resolverConflicto(rechazar = true) },
        onMarcarConflictos = { vm.resolverConflicto(rechazar = false) },
        onAprobarCancelacion = vm::aprobarCancelacion,
        onRechazarCancelacion = vm::rechazarCancelacion,
        onCancelarReserva = vm::abrirCancelacion,
        dialogoCancelacion = cancelacion,
        onMotivoCancelacionChange = vm::cambiarMotivoCancelacion,
        onEnviarCancelacion = vm::enviarCancelacion,
        onCerrarCancelacion = vm::cerrarCancelacion,
        onCerrarSesion = onCerrarSesion,
        cargarFoto = vm::descargarFoto,
    )
}

// Muestra un Toast cada vez que llega un mensaje nuevo y luego lo limpia
@Composable
private fun MostrarToast(mensaje: String?, onMostrado: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(mensaje) {
        mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            onMostrado()
        }
    }
}

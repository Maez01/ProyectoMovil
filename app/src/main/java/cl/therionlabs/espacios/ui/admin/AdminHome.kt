package cl.therionlabs.espacios.ui.admin

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.runtime.getValue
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
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.data.repository.GestionUsuariosRepository
import cl.therionlabs.espacios.ui.calendario.CalendarioReservas

object RutasAdmin {
    const val PANEL = "admin/panel"
    const val SOLICITUDES = "admin/solicitudes"
    const val USUARIOS = "admin/usuarios"
    const val CALENDARIO = "admin/calendario"
}

private data class PestanaAdmin(val ruta: String, val titulo: String, val icono: ImageVector)

private val pestanasAdmin = listOf(
    PestanaAdmin(RutasAdmin.PANEL, "Panel", Icons.Filled.Home),
    PestanaAdmin(RutasAdmin.SOLICITUDES, "Solicitudes", Icons.AutoMirrored.Filled.List),
    PestanaAdmin(RutasAdmin.USUARIOS, "Usuarios", Icons.Filled.Person),
    PestanaAdmin(RutasAdmin.CALENDARIO, "Calendario", Icons.Filled.DateRange),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHome(
    admin: UsuarioEntity,
    gestionRepo: GestionSolicitudesRepository,
    usuariosRepo: GestionUsuariosRepository,
    onCerrarSesion: () -> Unit,
    contenidoSolicitudes: @Composable () -> Unit,
) {
    val nav = rememberNavController()
    val rutaActual = nav.currentBackStackEntryAsState().value?.destination?.route

    val irA: (String) -> Unit = { ruta ->
        nav.navigate(ruta) {
            popUpTo(RutasAdmin.PANEL)
            launchSingleTop = true
        }
    }

    Scaffold(
        topBar = {
            // La pantalla de solicitudes ya trae su propia barra superior
            if (rutaActual != RutasAdmin.SOLICITUDES) {
                TopAppBar(
                    title = {
                        Text(
                            when (rutaActual) {
                                RutasAdmin.CALENDARIO -> "Calendario"
                                RutasAdmin.USUARIOS -> "Usuarios"
                                else -> "Panel de administración"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    },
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
            NavigationBar {
                pestanasAdmin.forEach { pestana ->
                    NavigationBarItem(
                        selected = rutaActual == pestana.ruta,
                        onClick = { irA(pestana.ruta) },
                        icon = { Icon(pestana.icono, contentDescription = null) },
                        label = { Text(pestana.titulo) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = RutasAdmin.PANEL,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = { fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 4 } },
            exitTransition = { fadeOut(tween(200)) },
        ) {
            composable(RutasAdmin.PANEL) {
                val vm: AdminViewModel = viewModel(factory = AdminViewModel.factory(gestionRepo))
                val resumen by vm.resumen.collectAsStateWithLifecycle()
                PanelAdminScreen(
                    nombre = admin.nombre,
                    resumen = resumen,
                    onVerSolicitudes = { irA(RutasAdmin.SOLICITUDES) },
                    onVerCalendario = { irA(RutasAdmin.CALENDARIO) },
                )
            }

            composable(RutasAdmin.SOLICITUDES) {
                contenidoSolicitudes()
            }

            composable(RutasAdmin.USUARIOS) {
                UsuariosAdmin(repo = usuariosRepo, adminId = admin.id)
            }

            composable(RutasAdmin.CALENDARIO) {
                CalendarioReservas(repo = gestionRepo)
            }
        }
    }
}
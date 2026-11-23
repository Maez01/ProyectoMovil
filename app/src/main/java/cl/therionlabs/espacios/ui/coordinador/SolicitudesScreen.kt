package cl.therionlabs.espacios.ui.coordinador

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.local.entity.SolicitudEntity
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.Rol
import cl.therionlabs.espacios.ui.theme.TherionEspaciosTheme
import cl.therionlabs.espacios.ui.relator.MiniaturaFoto
import cl.therionlabs.espacios.ui.theme.RojoError
import cl.therionlabs.espacios.ui.theme.VerdeExito
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// espacioLibre solo se usa en "En conflicto": true si la reserva que lo bloqueaba ya no existe
data class SolicitudItem(
    val detalle: SolicitudDetalle,
    val superpuestas: Int,
    val espacioLibre: Boolean = true,
)

data class RechazoUiState(val item: SolicitudItem, val motivo: String = "", val error: String? = null)

data class ConflictoUiState(val confirmada: SolicitudItem, val enConflicto: List<SolicitudEntity>)

private val formatoFecha = DateTimeFormatter.ofPattern("EEE dd MMM", Locale.forLanguageTag("es-CL"))

// Colores de los botones de acción (definidos en ui/theme/Color.kt)
private val VerdeAceptar = VerdeExito
private val RojoRechazar = RojoError

// Fondos de las etiquetas de "En conflicto"
private val FondoLiberado = Color(0xFFDDF1E3)
private val FondoOcupado = Color(0xFFF9DEDC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolicitudesScreen(
    items: List<SolicitudItem>,
    filtro: EstadoSolicitud,
    onCambiarFiltro: (EstadoSolicitud) -> Unit,
    onConfirmar: (SolicitudItem) -> Unit,
    onRechazar: (SolicitudItem) -> Unit,
    dialogoRechazo: RechazoUiState? = null,
    onMotivoChange: (String) -> Unit = {},
    onEnviarRechazo: () -> Unit = {},
    onCancelarRechazo: () -> Unit = {},
    avisoConflicto: ConflictoUiState? = null,
    onRechazarConflictos: () -> Unit = {},
    onMarcarConflictos: () -> Unit = {},
    onAprobarCancelacion: (SolicitudItem) -> Unit = {},
    onRechazarCancelacion: (SolicitudItem) -> Unit = {},
    onCancelarReserva: (SolicitudItem) -> Unit = {},
    dialogoCancelacion: RechazoUiState? = null,
    onMotivoCancelacionChange: (String) -> Unit = {},
    onEnviarCancelacion: () -> Unit = {},
    onCerrarCancelacion: () -> Unit = {},
    cargarFoto: suspend (Long, String) -> ByteArray? = { _, _ -> null },
    onCerrarSesion: (() -> Unit)? = null,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Solicitudes", fontWeight = FontWeight.Bold) },
                actions = {
                    if (onCerrarSesion != null) {
                        IconButton(onClick = onCerrarSesion) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FiltrosEstado(filtro = filtro, onCambiarFiltro = onCambiarFiltro)

            if (items.isEmpty()) {
                Text("No hay solicitudes en este estado", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(items, key = { it.detalle.solicitud.id }) { item ->
                        TarjetaSolicitud(
                            item = item,
                            onConfirmar = onConfirmar,
                            onRechazar = onRechazar,
                            onAprobarCancelacion = onAprobarCancelacion,
                            onRechazarCancelacion = onRechazarCancelacion,
                            onCancelarReserva = onCancelarReserva,
                            cargarFoto = cargarFoto,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    dialogoRechazo?.let { estado ->
        DialogoRechazo(
            estado = estado,
            onMotivoChange = onMotivoChange,
            onEnviar = onEnviarRechazo,
            onCancelar = onCancelarRechazo,
        )
    }

    dialogoCancelacion?.let { estado ->
        DialogoRechazo(
            estado = estado,
            onMotivoChange = onMotivoCancelacionChange,
            onEnviar = onEnviarCancelacion,
            onCancelar = onCerrarCancelacion,
            titulo = "Cancelar reserva confirmada",
            etiquetaMotivo = "Motivo de la cancelación",
            textoBoton = "Cancelar reserva",
            textoCerrar = "Volver",
        )
    }

    avisoConflicto?.let { estado ->
        DialogoConflicto(
            estado = estado,
            onRechazarTodas = onRechazarConflictos,
            onMarcar = onMarcarConflictos,
        )
    }
}

@Composable
private fun FiltrosEstado(filtro: EstadoSolicitud, onCambiarFiltro: (EstadoSolicitud) -> Unit) {
    val opciones = listOf(
        EstadoSolicitud.PENDIENTE,
        EstadoSolicitud.CONFIRMADA,
        EstadoSolicitud.RECHAZADA,
        EstadoSolicitud.EN_CONFLICTO,
        EstadoSolicitud.CANCELACION_SOLICITADA,
        EstadoSolicitud.EN_USO,
        EstadoSolicitud.NO_UTILIZADA,
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        opciones.forEach { estado ->
            FilterChip(
                selected = filtro == estado,
                onClick = { onCambiarFiltro(estado) },
                label = { Text(estado.etiqueta) },
            )
        }
    }
}

@Composable
private fun TarjetaSolicitud(
    item: SolicitudItem,
    onConfirmar: (SolicitudItem) -> Unit,
    onRechazar: (SolicitudItem) -> Unit,
    onAprobarCancelacion: (SolicitudItem) -> Unit,
    onRechazarCancelacion: (SolicitudItem) -> Unit,
    onCancelarReserva: (SolicitudItem) -> Unit,
    cargarFoto: suspend (Long, String) -> ByteArray?,
    modifier: Modifier = Modifier,
) {
    val solicitud = item.detalle.solicitud
    val fecha = LocalDate.parse(solicitud.fecha).format(formatoFecha)

    Card(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${item.detalle.espacio.codigo} · $fecha",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                when {
                    solicitud.estado == EstadoSolicitud.EN_CONFLICTO ->
                        if (item.espacioLibre) {
                            EtiquetaChica("Espacio liberado", FondoLiberado, VerdeExito)
                        } else {
                            EtiquetaChica("Espacio ocupado", FondoOcupado, RojoError)
                        }
                    item.superpuestas > 0 ->
                        EtiquetaChica("Coincide con ${item.superpuestas}", Color(0xFFFFE8B0), Color(0xFF5C3D00))
                }
            }
            Text("${item.detalle.horario()} · ${solicitud.actividad}", style = MaterialTheme.typography.bodyMedium)
            Text("Relator: ${item.detalle.relator.nombre}", style = MaterialTheme.typography.bodySmall)

            if (solicitud.estado == EstadoSolicitud.PENDIENTE || solicitud.estado == EstadoSolicitud.EN_CONFLICTO) {
                val haptico = LocalHapticFeedback.current
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.End),
                ) {
                    BotonAccion(
                        icono = Icons.Filled.Close,
                        descripcion = "Rechazar",
                        color = RojoRechazar,
                        onClick = {
                            haptico.performHapticFeedback(HapticFeedbackType.Reject)
                            onRechazar(item)
                        },
                    )
                    // Pendiente: siempre. En conflicto: solo si el espacio ya se liberó
                    val puedeConfirmar = solicitud.estado == EstadoSolicitud.PENDIENTE || item.espacioLibre
                    if (puedeConfirmar) {
                        BotonAccion(
                            icono = Icons.Filled.Check,
                            descripcion = "Confirmar",
                            color = VerdeAceptar,
                            onClick = {
                                haptico.performHapticFeedback(HapticFeedbackType.Confirm)
                                onConfirmar(item)
                            },
                        )
                    }
                }
            } else if (solicitud.estado == EstadoSolicitud.CANCELACION_SOLICITADA) {
                Text(
                    "El relator pidió cancelar esta reserva confirmada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val haptico = LocalHapticFeedback.current
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.End),
                ) {
                    BotonAccion(
                        icono = Icons.Filled.Close,
                        descripcion = "Rechazar",
                        color = RojoRechazar,
                        onClick = {
                            haptico.performHapticFeedback(HapticFeedbackType.Reject)
                            onRechazarCancelacion(item)
                        },
                    )
                    BotonAccion(
                        icono = Icons.Filled.Check,
                        descripcion = "Aprobar",
                        color = VerdeAceptar,
                        onClick = {
                            haptico.performHapticFeedback(HapticFeedbackType.Confirm)
                            onAprobarCancelacion(item)
                        },
                    )
                }
            } else if (solicitud.estado == EstadoSolicitud.CONFIRMADA) {
                Text("Estado: ${solicitud.estado.etiqueta}", style = MaterialTheme.typography.labelLarge)
                // Emergencia (licencia, sala con problemas...): el coordinador cancela con motivo
                TextButton(
                    onClick = { onCancelarReserva(item) },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Cancelar reserva", color = RojoRechazar)
                }
            } else {
                Text("Estado: ${solicitud.estado.etiqueta}", style = MaterialTheme.typography.labelLarge)
            }

            // Fotos de inicio y término: para revisar si la sala se recibió y entregó en buen estado
            if (solicitud.fotoAntes != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    MiniaturaFoto(
                        titulo = "Inicio",
                        foto = solicitud.fotoAntes,
                        cargar = { cargarFoto(solicitud.id, "antes") },
                    )
                    MiniaturaFoto(
                        titulo = "Término",
                        foto = solicitud.fotoDespues,
                        cargar = { cargarFoto(solicitud.id, "despues") },
                    )
                }
            }
        }
    }
}

// Etiqueta redondeada pequeña ("Coincide con 2", "Espacio liberado"...)
@Composable
private fun EtiquetaChica(texto: String, fondo: Color, colorTexto: Color) {
    Surface(color = fondo, shape = RoundedCornerShape(50)) {
        Text(
            texto,
            color = colorTexto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

// Botón redondo con ícono y una etiqueta pequeña abajo
@Composable
private fun BotonAccion(
    icono: ImageVector,
    descripcion: String,
    color: Color,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledIconButton(
            onClick = onClick,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = color,
                contentColor = Color.White,
            ),
            modifier = Modifier.size(52.dp),
        ) {
            Icon(icono, contentDescription = descripcion, modifier = Modifier.size(28.dp))
        }
        Text(descripcion, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun DialogoRechazo(
    estado: RechazoUiState,
    onMotivoChange: (String) -> Unit,
    onEnviar: () -> Unit,
    onCancelar: () -> Unit,
    titulo: String = "Rechazar solicitud",
    etiquetaMotivo: String = "Motivo del rechazo",
    textoBoton: String = "Rechazar",
    textoCerrar: String = "Cancelar",
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        icon = { Icon(Icons.Filled.Warning, contentDescription = null) },
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${estado.item.detalle.espacio.codigo} · ${estado.item.detalle.horario()}")
                OutlinedTextField(
                    value = estado.motivo,
                    onValueChange = onMotivoChange,
                    label = { Text(etiquetaMotivo) },
                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    isError = estado.error != null,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                AnimatedVisibility(visible = estado.error != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            estado.error.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onEnviar, colors = ButtonDefaults.buttonColors(containerColor = RojoRechazar)) {
                Text(textoBoton)
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(textoCerrar) } },
    )
}

@Composable
private fun DialogoConflicto(
    estado: ConflictoUiState,
    onRechazarTodas: () -> Unit,
    onMarcar: () -> Unit,
) {
    val detalle = estado.confirmada.detalle
    AlertDialog(
        onDismissRequest = {}, // no se cierra tocando afuera: hay que elegir una opción
        icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Aviso de conflicto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Confirmaste ${detalle.espacio.codigo} · ${detalle.horario()}.")
                Text(
                    "${estado.enConflicto.size} solicitud(es) pendiente(s) pedían el mismo espacio " +
                        "en ese horario. ¿Qué quieres hacer con ellas?"
                )
                Text(
                    "Si las dejas en espera, podrás confirmar una de ellas más adelante " +
                        "si la reserva confirmada se cancela.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onRechazarTodas, colors = ButtonDefaults.buttonColors(containerColor = RojoRechazar)) {
                Text("Rechazarlas")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onMarcar,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            ) {
                Text("Dejar en espera")
            }
        },
    )
}

// ---------- Vista previa con datos falsos ----------

@Preview(showBackground = true)
@Composable
private fun SolicitudesScreenPreview() {
    val espacio = EspacioEntity(1, "CTI-101", "CTI", 30, tieneProyector = true, tieneClimatizacion = true)
    val relator1 = UsuarioEntity(3, "Relator Demo Uno", "relator1@therionlabs.cl", "x", Rol.RELATOR)
    val relator2 = UsuarioEntity(4, "Relator Demo Dos", "relator2@therionlabs.cl", "x", Rol.RELATOR)
    val items = listOf(
        SolicitudItem(SolicitudDetalle(SolicitudEntity(1, 1, 3, "2026-10-26", 3, 5, "Excel Avanzado"), espacio, relator1), 1),
        SolicitudItem(SolicitudDetalle(SolicitudEntity(2, 1, 4, "2026-10-26", 4, 5, "Inducción"), espacio, relator2), 1),
    )
    TherionEspaciosTheme {
        SolicitudesScreen(
            items = items,
            filtro = EstadoSolicitud.PENDIENTE,
            onCambiarFiltro = {},
            onConfirmar = {},
            onRechazar = {},
        )
    }
}
package cl.therionlabs.espacios.ui.relator

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.therionlabs.espacios.data.local.AlmacenFotos
import cl.therionlabs.espacios.data.local.MomentoFoto
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.local.entity.SolicitudEntity
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.Rol
import cl.therionlabs.espacios.domain.ValidadorReserva
import cl.therionlabs.espacios.ui.theme.TherionEspaciosTheme

@Composable
fun MisSolicitudesScreen(
    lista: List<SolicitudDetalle>?,
    puedeAbrirCamaraUso: (SolicitudEntity) -> Boolean,
    onFotoInicialTomada: (SolicitudEntity, String) -> Unit,
    onFotoFinalTomada: (SolicitudEntity, String) -> Unit,
    onCancelar: (SolicitudEntity) -> Unit,
    onMensaje: (String) -> Unit,
    cargarFoto: suspend (Long, String) -> ByteArray?,
) {
    val context = LocalContext.current

    // Qué foto se está tomando mientras la cámara está abierta.
    var fotoSolicitudId by rememberSaveable { mutableStateOf<Long?>(null) }
    var fotoMomento by rememberSaveable { mutableStateOf<MomentoFoto?>(null) }

    // Lanzador de la camara del sistema; Devuelve true si la foto se guardo
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { guardada ->
        val id = fotoSolicitudId
        val momento = fotoMomento
        val solicitud = lista?.find { it.solicitud.id == id }?.solicitud
        if (guardada && solicitud != null && momento != null) {
            val ruta = AlmacenFotos.crearArchivo(context, solicitud.id, momento).absolutePath
            when (momento) {
                MomentoFoto.ANTES -> onFotoInicialTomada(solicitud, ruta)
                MomentoFoto.DESPUES -> onFotoFinalTomada(solicitud, ruta)
            }
        }
        fotoSolicitudId = null
        fotoMomento = null
    }

    fun abrirCamara(solicitud: SolicitudEntity, momento: MomentoFoto) {
        val archivo = AlmacenFotos.crearArchivo(context, solicitud.id, momento)
        fotoSolicitudId = solicitud.id
        fotoMomento = momento
        try {
            camara.launch(AlmacenFotos.uriPara(context, archivo))
        } catch (e: ActivityNotFoundException) {
            fotoSolicitudId = null
            fotoMomento = null
            onMensaje("Permita que esta aplicacion pueda hacer uso de la cámara")
        }
    }

    // Solicitud del relator para cancelar una reserva
    var porCancelar by remember { mutableStateOf<SolicitudEntity?>(null) }

    when {
        lista == null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        lista.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Aún no tienes solicitudes", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        else -> LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(lista, key = { it.solicitud.id }) { detalle ->
                TarjetaSolicitud(
                    detalle = detalle,
                    onConfirmarUso = {
                        if (puedeAbrirCamaraUso(detalle.solicitud)) abrirCamara(detalle.solicitud, MomentoFoto.ANTES)
                    },
                    onFotoFinal = { abrirCamara(detalle.solicitud, MomentoFoto.DESPUES) },
                    onCancelar = { porCancelar = detalle.solicitud },
                    cargarFoto = { momento -> cargarFoto(detalle.solicitud.id, momento) },
                )
            }
        }
    }

    // Confirmación antes de cancelar
    porCancelar?.let { solicitud ->
        AlertDialog(
            onDismissRequest = { porCancelar = null },
            title = { Text("Cancelar solicitud") },
            text = {
                Text(
                    if (solicitud.estado == EstadoSolicitud.CONFIRMADA) {
                        "¿Pedir la cancelación de \"${solicitud.actividad}\"? El coordinador debe aprobarla."
                    } else {
                        "¿Seguro que quieres cancelar \"${solicitud.actividad}\"? El espacio quedará libre."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onCancelar(solicitud)
                    porCancelar = null
                }) { Text("Sí, cancelar") }
            },
            dismissButton = { TextButton(onClick = { porCancelar = null }) { Text("Volver") } },
        )
    }
}

// Tarjeta de una solicitud
@Composable
private fun TarjetaSolicitud(
    detalle: SolicitudDetalle,
    onConfirmarUso: () -> Unit,
    onFotoFinal: () -> Unit,
    onCancelar: () -> Unit,
    cargarFoto: suspend (String) -> ByteArray?,
) {
    val s = detalle.solicitud
    var expandida by remember { mutableStateOf(false) }

    ElevatedCard(
        onClick = { expandida = !expandida },
        modifier = Modifier.fillMaxWidth().animateContentSize(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Siempre visible: actividad, estado, espacio y horario
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.actividad,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                EtiquetaEstado(s.estado)
            }
            Text("${detalle.espacio.codigo} · ${s.fecha} · ${detalle.horario()}")

            // Solo al expandir
            if (expandida) {
                Text(
                    "Zona ${detalle.espacio.zona} · ${detalle.espacio.equipamiento()}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                s.motivo?.let { Text("Motivo: $it", color = MaterialTheme.colorScheme.error) }

                if (s.estado == EstadoSolicitud.CONFIRMADA) {
                    Text(
                        "Al llegar al espacio, confirma el uso tomando una foto de cómo lo encuentras.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                // Fotos de la reserva
                if (s.fotoAntes != null || s.estado == EstadoSolicitud.EN_USO) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        MiniaturaFoto(titulo = "Inicio", foto = s.fotoAntes, cargar = { cargarFoto("antes") })
                        MiniaturaFoto(titulo = "Término", foto = s.fotoDespues, cargar = { cargarFoto("despues") })
                    }
                }

                // Acciones según el estado
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    if (s.estado == EstadoSolicitud.PENDIENTE ||
                        s.estado == EstadoSolicitud.EN_CONFLICTO ||
                        s.estado == EstadoSolicitud.CONFIRMADA
                    ) {
                        OutlinedButton(onClick = onCancelar) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                            Text("Cancelar", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                    if (s.estado == EstadoSolicitud.CONFIRMADA) {
                        Button(onClick = onConfirmarUso) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Text("Confirmar uso", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                    if (ValidadorReserva.puedeSubirFotoDespues(s.estado, s.fotoAntes, s.fotoDespues)) {
                        Button(onClick = onFotoFinal) {
                            Icon(Icons.Filled.Done, contentDescription = null)
                            Text("Foto de término", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

// ---------- Vista previa con datos falsos ----------

@Preview(showBackground = true)
@Composable
private fun MisSolicitudesScreenPreview() {
    val relator = UsuarioEntity(3, "Relator Demo Uno", "relator1@therion.cl", "Relator123", Rol.RELATOR)
    val espacio = EspacioEntity(1, "CTI-101", "CTI", 30, tieneProyector = true, tieneClimatizacion = true)
    val lista = listOf(
        SolicitudDetalle(
            SolicitudEntity(1, 1, 3, "2026-11-02", 3, 4, "Taller de Kotlin", EstadoSolicitud.PENDIENTE),
            espacio, relator,
        ),
        SolicitudDetalle(
            SolicitudEntity(2, 1, 3, "2026-11-04", 9, 10, "Charla de innovación", EstadoSolicitud.RECHAZADA, motivo = "Espacio en mantención"),
            espacio, relator,
        ),
    )
    TherionEspaciosTheme {
        MisSolicitudesScreen(
            lista = lista,
            puedeAbrirCamaraUso = { false },
            onFotoInicialTomada = { _, _ -> },
            onFotoFinalTomada = { _, _ -> },
            onCancelar = {},
            onMensaje = {},
            cargarFoto = { _, _ -> null },
        )
    }
}
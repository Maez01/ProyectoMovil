package cl.therionlabs.espacios.ui.relator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import cl.therionlabs.espacios.ui.theme.TextoOscuro
import cl.therionlabs.espacios.ui.theme.TherionEspaciosTheme
import java.time.LocalDate

@Composable
fun InicioRelatorScreen(
    nombre: String,
    lista: List<SolicitudDetalle>?,
    onBuscar: () -> Unit,
    onMisSolicitudes: () -> Unit,
) {
    val solicitudes = lista.orEmpty()
    val pendientes = solicitudes.count { it.solicitud.estado == EstadoSolicitud.PENDIENTE }
    val confirmadas = solicitudes.count { it.solicitud.estado == EstadoSolicitud.CONFIRMADA }
    val hoy = LocalDate.now().toString()
    val proxima = solicitudes.firstOrNull {
        it.solicitud.estado == EstadoSolicitud.CONFIRMADA && it.solicitud.fecha >= hoy
    }
    val sinFotoFinal = solicitudes.firstOrNull {
        it.solicitud.estado == EstadoSolicitud.EN_USO && it.solicitud.fotoDespues == null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Hola, $nombre", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        // Aviso de foto pendiente
        AnimatedVisibility(visible = sinFotoFinal != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = colorEstado(EstadoSolicitud.PENDIENTE)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = TextoOscuro)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Tienes una reserva en uso",
                            color = TextoOscuro,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Al terminar, toma la foto de término del espacio.",
                            color = TextoOscuro,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    TextButton(onClick = onMisSolicitudes) { Text("Ir") }
                }
            }
        }

        // Contadores
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaContador("Pendientes", pendientes, colorEstado(EstadoSolicitud.PENDIENTE), Modifier.weight(1f))
            TarjetaContador("Confirmadas", confirmadas, colorEstado(EstadoSolicitud.CONFIRMADA), Modifier.weight(1f))
        }

        // Próxima reserva confirmada
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Próxima reserva", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (proxima == null) {
                    Text("No tienes reservas confirmadas próximas", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(proxima.solicitud.actividad, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${proxima.espacio.codigo} · ${LocalDate.parse(proxima.solicitud.fecha).format(FORMATO_FECHA)}",
                    )
                    Text(proxima.horario(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Accesos rápidos
        Button(onClick = onBuscar, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Text("Buscar espacio", modifier = Modifier.padding(start = 8.dp))
        }
        OutlinedButton(onClick = onMisSolicitudes, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
            Text("Ver mis solicitudes", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

// Tarjeta con un número grande y su descripción
@Composable
private fun TarjetaContador(titulo: String, cantidad: Int, color: Color, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = color), modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("$cantidad", style = MaterialTheme.typography.headlineMedium, color = TextoOscuro, fontWeight = FontWeight.Bold)
            Text(titulo, style = MaterialTheme.typography.bodyMedium, color = TextoOscuro)
        }
    }
}

// ---------- Vista previa con datos falsos ----------

@Preview(showBackground = true)
@Composable
private fun InicioRelatorScreenPreview() {
    val relator = UsuarioEntity(3, "Relator Demo Uno", "relator1@therion.cl", "Relator123", Rol.RELATOR)
    val espacio = EspacioEntity(1, "CTI-101", "CTI", 30, tieneProyector = true, tieneClimatizacion = true)
    val lista = listOf(
        SolicitudDetalle(
            SolicitudEntity(1, 1, 3, "2026-11-02", 3, 4, "Taller de Kotlin", EstadoSolicitud.CONFIRMADA),
            espacio, relator,
        ),
        SolicitudDetalle(
            SolicitudEntity(2, 1, 3, "2026-11-05", 9, 10, "Charla de innovación", EstadoSolicitud.PENDIENTE),
            espacio, relator,
        ),
    )
    TherionEspaciosTheme {
        InicioRelatorScreen(
            nombre = "Relator Demo Uno",
            lista = lista,
            onBuscar = {},
            onMisSolicitudes = {},
        )
    }
}
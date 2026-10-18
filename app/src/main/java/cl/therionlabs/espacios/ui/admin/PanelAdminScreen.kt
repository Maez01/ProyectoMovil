package cl.therionlabs.espacios.ui.admin

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.therionlabs.espacios.data.repository.SolicitudRepository
import cl.therionlabs.espacios.ui.calendario.DiaCalendario
import cl.therionlabs.espacios.ui.relator.ColorLibre
import cl.therionlabs.espacios.ui.relator.ColorOcupado
import cl.therionlabs.espacios.ui.theme.TextoOscuro


@Composable
fun PanelAdminScreen(
    nombre: String,
    resumen: ResumenAdmin,
    onVerSolicitudes: () -> Unit,
    onVerCalendario: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Hola, $nombre", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Resumen del sistema", color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaIndicador("Pendientes", resumen.pendientes, Icons.Filled.Info, Color(0xFFFFF1CC), onVerSolicitudes, Modifier.weight(1f))
            TarjetaIndicador("En conflicto", resumen.enConflicto, Icons.Filled.Warning, ColorOcupado, onVerSolicitudes, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaIndicador("No utilizadas", resumen.noUtilizadas, Icons.Filled.CheckCircle, Color(0xFFE6E8EC), onVerSolicitudes, Modifier.weight(1f))
            TarjetaIndicador("Reservas hoy", resumen.reservasHoy, Icons.Filled.DateRange, ColorLibre, onVerCalendario, Modifier.weight(1f))
        }

        Text("Por revisar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (resumen.porRevisar.isEmpty()) {
            Text("No hay solicitudes pendientes", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            resumen.porRevisar.forEach { detalle ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(detalle.solicitud.actividad, fontWeight = FontWeight.Bold)
                        Text("${detalle.espacio.codigo} · ${detalle.solicitud.fecha} · ${detalle.horario()}")
                        Text(detalle.relator.nombre, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        OutlinedButton(onClick = onVerSolicitudes, modifier = Modifier.fillMaxWidth()) { Text("Gestionar solicitudes") }
        OutlinedButton(onClick = onVerCalendario, modifier = Modifier.fillMaxWidth()) { Text("Ver calendario semanal") }
    }
}

@Composable
private fun TarjetaIndicador(
    titulo: String,
    valor: Int,
    icono: ImageVector,
    fondo: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val valorAnimado by animateIntAsState(targetValue = valor, animationSpec = tween(600), label = titulo)

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = fondo),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, contentDescription = null, tint = TextoOscuro)
                Text(
                    titulo,
                    color = TextoOscuro,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            Text(
                valorAnimado.toString(),
                color = TextoOscuro,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
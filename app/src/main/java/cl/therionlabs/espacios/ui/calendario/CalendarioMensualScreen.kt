package cl.therionlabs.espacios.ui.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ES_CL = Locale.forLanguageTag("es-CL")
private val FORMATO_MES = DateTimeFormatter.ofPattern("MMMM yyyy", ES_CL)
private val FORMATO_DIA_LARGO = DateTimeFormatter.ofPattern("EEEE dd 'de' MMMM", ES_CL)
private val DIAS_SEMANA = listOf("L", "M", "M", "J", "V", "S", "D")

@Composable
fun CalendarioMensualScreen(
    estado: CalendarioMensualUiState,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onHoy: () -> Unit,
    onSeleccionarDia: (LocalDate) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // Mes actual con flechas, igual que el calendario semanal
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onAnterior) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
            }
            Text(
                text = estado.mes.format(FORMATO_MES).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSiguiente) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
            }
            TextButton(onClick = onHoy) { Text("Hoy") }
        }

        // Encabezado L M M J V S D
        Row(modifier = Modifier.fillMaxWidth()) {
            DIAS_SEMANA.forEach { dia ->
                Text(
                    text = dia,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        CuadriculaMes(estado = estado, onSeleccionarDia = onSeleccionarDia)

        // Leyenda: los números en rojo son feriados (vienen de la API externa)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 6.dp),
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.error, CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Feriado (fuente: date.nager.at)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        // Día tocado: nombre del feriado (si corresponde) y sus reservas
        Text(
            text = estado.diaSeleccionado.format(FORMATO_DIA_LARGO).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        estado.feriadoDelDia?.let { nombre ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Feriado: $nombre",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (estado.reservasDelDia.isEmpty()) {
            Text(
                "Sin reservas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                items(estado.reservasDelDia, key = { it.solicitud.id }) { reserva -> TarjetaReserva(reserva) }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun CuadriculaMes(
    estado: CalendarioMensualUiState,
    onSeleccionarDia: (LocalDate) -> Unit,
) {
    // Casillas vacías antes del día 1 (la semana parte el lunes)
    val espaciosAntes = estado.mes.atDay(1).dayOfWeek.value - 1
    val diasDelMes = estado.mes.lengthOfMonth()
    val totalCeldas = ((espaciosAntes + diasDelMes + 6) / 7) * 7

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        (0 until totalCeldas).chunked(7).forEach { semana ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                semana.forEach { celda ->
                    val numero = celda - espaciosAntes + 1
                    if (numero in 1..diasDelMes) {
                        val fecha = estado.mes.atDay(numero)
                        CeldaDia(
                            fecha = fecha,
                            cantidad = estado.reservasPorDia[fecha]?.size ?: 0,
                            esFeriado = fecha in estado.feriados,
                            seleccionado = fecha == estado.diaSeleccionado,
                            onClick = { onSeleccionarDia(fecha) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CeldaDia(
    fecha: LocalDate,
    cantidad: Int,
    esFeriado: Boolean,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val esHoy = fecha == LocalDate.now()
    val colores = MaterialTheme.colorScheme
    val fondo = when {
        seleccionado -> colores.primary
        esHoy -> colores.primaryContainer
        else -> Color.Transparent
    }
    val colorTexto = when {
        seleccionado -> colores.onPrimary
        esFeriado -> colores.error
        esHoy -> colores.onPrimaryContainer
        else -> colores.onSurface
    }

    Surface(
        onClick = onClick,
        color = fondo,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.aspectRatio(1f),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "${fecha.dayOfMonth}",
                color = colorTexto,
                fontWeight = if (esHoy || seleccionado || esFeriado) FontWeight.Bold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium,
            )
            // Burbuja con la cantidad de reservas del día
            if (cantidad > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp)
                        .background(if (seleccionado) colores.onPrimary else colores.primary, CircleShape),
                ) {
                    Text(
                        text = "$cantidad",
                        fontSize = 10.sp,
                        color = if (seleccionado) colores.primary else colores.onPrimary,
                    )
                }
            }
        }
    }
}
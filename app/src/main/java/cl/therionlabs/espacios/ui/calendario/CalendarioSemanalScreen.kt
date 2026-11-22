package cl.therionlabs.espacios.ui.calendario

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.ui.relator.EtiquetaEstado
import cl.therionlabs.espacios.ui.relator.colorEstado
import cl.therionlabs.espacios.ui.theme.TextoOscuro
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMATO_DIA = DateTimeFormatter.ofPattern("EEEE dd/MM", Locale.forLanguageTag("es-CL"))
private val FORMATO_CORTO = DateTimeFormatter.ofPattern("dd/MM")
private val FORMATO_LARGO = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun CalendarioSemanalScreen(
    estado: CalendarioUiState,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onHoy: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onAnterior) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Semana anterior")
            }
            Text(
                text = "${estado.inicioSemana.format(FORMATO_CORTO)} – ${estado.finSemana.format(FORMATO_LARGO)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSiguiente) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Semana siguiente")
            }
            TextButton(onClick = onHoy) { Text("Hoy") }
        }

        AnimatedContent(
            targetState = estado,
            contentKey = { it.inicioSemana },
            transitionSpec = {
                val haciaAdelante = targetState.inicioSemana > initialState.inicioSemana
                val direccion = if (haciaAdelante) 1 else -1
                (slideInHorizontally { it * direccion } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it * direccion } + fadeOut())
            },
            label = "semana",
        ) { semana ->
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                semana.dias.forEach { dia ->
                    item(key = dia.fecha.toString()) { EncabezadoDia(dia.fecha) }
                    if (dia.reservas.isEmpty()) {
                        item(key = "vacio-${dia.fecha}") {
                            Text(
                                "Sin reservas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                            )
                        }
                    } else {
                        items(dia.reservas, key = { it.solicitud.id }) { reserva -> TarjetaReserva(reserva) }
                    }
                }
                item { Spacer(Modifier.padding(8.dp)) }
            }
        }
    }
}

@Composable
private fun EncabezadoDia(fecha: LocalDate) {
    val esHoy = fecha == LocalDate.now()
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(
            text = fecha.format(FORMATO_DIA).replaceFirstChar { it.uppercase() } + if (esHoy) " · Hoy" else "",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (esHoy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
internal fun TarjetaReserva(reserva: SolicitudDetalle) {
    Surface(
        color = colorEstado(reserva.solicitud.estado),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    reserva.horario(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextoOscuro,
                    modifier = Modifier.weight(1f),
                )
                EtiquetaEstado(reserva.solicitud.estado)
            }
            Text("${reserva.espacio.codigo} · ${reserva.solicitud.actividad}", color = TextoOscuro)
            Text(
                reserva.relator.nombre,
                style = MaterialTheme.typography.bodySmall,
                color = TextoOscuro,
            )
        }
    }
}
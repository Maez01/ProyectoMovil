package cl.therionlabs.espacios.ui.relator

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.domain.Modulo
import cl.therionlabs.espacios.domain.ModulosHorarios
import cl.therionlabs.espacios.ui.theme.TextoOscuro
import cl.therionlabs.espacios.ui.theme.TherionEspaciosTheme
import java.time.LocalDate

@Composable
fun DisponibilidadScreen(
    estado: DisponibilidadUiState,
    onMoverDia: (Long) -> Unit,
) {
    val espacio = estado.espacio
    if (espacio == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Elige un espacio desde la búsqueda")
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Datos del espacio
        Text(espacio.codigo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Zona ${espacio.zona} · ${espacio.capacidad} personas")
        Text(espacio.equipamiento(), color = MaterialTheme.colorScheme.onSurfaceVariant)

        // Cambio de día con flechas
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
            IconButton(onClick = { onMoverDia(-1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Día anterior")
            }
            Text(
                estado.fecha.format(FORMATO_FECHA),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onMoverDia(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Día siguiente")
            }
        }

        // Leyenda de colores
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            Leyenda(ColorLibre, "Libre")
            Leyenda(ColorOcupado, "Ocupado")
        }

        // Lista de los 20 módulos del día
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ModulosHorarios.lista, key = { it.numero }) { modulo ->
                FilaModulo(modulo = modulo, ocupado = modulo.numero in estado.ocupados)
            }
        }
    }
}

@Composable
private fun FilaModulo(modulo: Modulo, ocupado: Boolean) {
    val fondo by animateColorAsState(
        targetValue = if (ocupado) ColorOcupado else ColorLibre,
        label = "colorModulo",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(fondo)
            .padding(12.dp),
    ) {
        Text("Módulo ${modulo.numero}", color = TextoOscuro, modifier = Modifier.weight(1f))
        Text(modulo.rango(), color = TextoOscuro, modifier = Modifier.weight(1f))
        Text(
            if (ocupado) "Ocupado" else "Libre",
            color = TextoOscuro,
            fontWeight = FontWeight.Bold,
        )
    }
}

// Cuadrito de color con su significado
@Composable
private fun Leyenda(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium)
    }
}

// ---------- Vista previa con datos falsos ----------

@Preview(showBackground = true)
@Composable
private fun DisponibilidadScreenPreview() {
    TherionEspaciosTheme {
        DisponibilidadScreen(
            estado = DisponibilidadUiState(
                espacio = EspacioEntity(1, "CTI-101", "CTI", 30, tieneProyector = true, tieneClimatizacion = true),
                fecha = LocalDate.of(2026, 11, 2),
                ocupados = setOf(3, 4, 9, 10, 11),
            ),
            onMoverDia = {},
        )
    }
}
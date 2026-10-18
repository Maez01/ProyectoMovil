package cl.therionlabs.espacios.ui.relator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.domain.ValidadorReserva
import cl.therionlabs.espacios.ui.theme.TherionEspaciosTheme
import java.time.LocalDate

@Composable
fun NuevaSolicitudScreen(
    form: SolicitudFormState,
    fecha: LocalDate?,
    horarioTexto: String?,
    horas: Int,
    onCambiarActividad: (String) -> Unit,
    onEnviar: () -> Unit,
    onVerMisSolicitudes: () -> Unit,
) {
    val espacio = form.espacio
    if (espacio == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Elige un espacio desde la búsqueda")
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Resumen de lo elegido en la búsqueda
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Resumen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FilaDato(Icons.Filled.Place, "${espacio.codigo} · Zona ${espacio.zona}")
                FilaDato(Icons.Filled.DateRange, fecha?.format(FORMATO_FECHA).orEmpty())
                Text(
                    "Horario: ${horarioTexto.orEmpty()} ($horas h. académicas)",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Único campo del formulario: la actividad (RF05)
        OutlinedTextField(
            value = form.actividad,
            onValueChange = onCambiarActividad,
            label = { Text("Curso o actividad") },
            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
            trailingIcon = {
                if (form.errorActividad != null) {
                    Icon(Icons.Filled.Warning, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                }
            },
            isError = form.errorActividad != null,
            supportingText = {
                // Muestra el error o, si no hay, el contador de caracteres
                Text(form.errorActividad ?: "${form.actividad.length}/${ValidadorReserva.MAX_ACTIVIDAD}")
            },
            enabled = !form.enviada,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = onEnviar,
            enabled = !form.enviando && !form.enviada,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            if (form.enviando) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                Text("Enviar solicitud", modifier = Modifier.padding(start = 8.dp))
            }
        }

        // Confirmación animada: la solicitud quedó Pendiente
        AnimatedVisibility(visible = form.enviada, enter = fadeIn() + scaleIn()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ColorLibre),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                    Text("Solicitud enviada", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Quedó Pendiente hasta que un Coordinador la revise.")
                    TextButton(onClick = onVerMisSolicitudes) { Text("Ver mis solicitudes") }
                }
            }
        }
    }
}

// Ícono + texto en una línea, para el resumen
@Composable
private fun FilaDato(icono: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(texto)
    }
}

// ---------- Vista previa con datos falsos ----------

@Preview(showBackground = true)
@Composable
private fun NuevaSolicitudScreenPreview() {
    TherionEspaciosTheme {
        NuevaSolicitudScreen(
            form = SolicitudFormState(
                espacio = EspacioEntity(1, "CTI-101", "CTI", 30, tieneProyector = true, tieneClimatizacion = true),
                actividad = "",
                errorActividad = "Ingresa el nombre del curso o actividad",
            ),
            fecha = LocalDate.of(2026, 11, 2),
            horarioTexto = "09:31 - 10:50",
            horas = 2,
            onCambiarActividad = {},
            onEnviar = {},
            onVerMisSolicitudes = {},
        )
    }
}
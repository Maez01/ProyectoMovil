package cl.therionlabs.espacios.ui.relator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.repository.Equipo
import cl.therionlabs.espacios.domain.ModulosHorarios
import cl.therionlabs.espacios.ui.theme.TherionEspaciosTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun BuscarEspaciosScreen(
    estado: BusquedaUiState,
    zonas: List<String>,
    onCambiarFecha: (LocalDate) -> Unit,
    onCambiarModulo: (Int) -> Unit,
    onCambiarHoras: (Int) -> Unit,
    onCambiarCapacidad: (String) -> Unit,
    onCambiarZona: (String?) -> Unit,
    onAlternarEquipo: (Equipo) -> Unit,
    onBuscar: () -> Unit,
    onVerDisponibilidad: (EspacioEntity) -> Unit,
    onSolicitar: (EspacioEntity) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // ----- Fecha -----
        item {
            Column {
                Text("¿Qué día lo necesitas?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                SelectorFecha(fecha = estado.fecha, error = estado.errorFecha, onFecha = onCambiarFecha)
            }
        }

        // ----- Horario -----
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Horario", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Módulo de inicio", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ModulosHorarios.lista) { modulo ->
                        FilterChip(
                            selected = estado.moduloInicio == modulo.numero,
                            onClick = { onCambiarModulo(modulo.numero) },
                            label = { Text("M${modulo.numero} · ${modulo.rango()}") },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Horas académicas", modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { onCambiarHoras(estado.horas - 1) }) { Text("−") }
                    Text(
                        "${estado.horas}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    OutlinedButton(onClick = { onCambiarHoras(estado.horas + 1) }) { Text("+") }
                }
                estado.horarioTexto?.let {
                    Text("Horario: $it", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                MensajeError(estado.errorModulos)
            }
        }

        // ----- Filtros opcionales -----
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Filtros (opcionales)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = estado.capacidadTexto,
                    onValueChange = onCambiarCapacidad,
                    label = { Text("Capacidad mínima") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    trailingIcon = {
                        if (estado.errorCapacidad != null) {
                            Icon(Icons.Filled.Warning, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                        }
                    },
                    isError = estado.errorCapacidad != null,
                    supportingText = { estado.errorCapacidad?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Zona", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = estado.zona == null,
                            onClick = { onCambiarZona(null) },
                            label = { Text("Todas") },
                        )
                    }
                    items(zonas) { zona ->
                        FilterChip(
                            selected = estado.zona == zona,
                            onClick = { onCambiarZona(zona) },
                            label = { Text(zona) },
                        )
                    }
                }
                Text("Equipamiento", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Equipo.entries) { equipo ->
                        val marcado = equipo in estado.equipos
                        FilterChip(
                            selected = marcado,
                            onClick = { onAlternarEquipo(equipo) },
                            label = { Text(equipo.etiqueta) },
                            leadingIcon = if (marcado) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            } else null,
                        )
                    }
                }
            }
        }

        // ----- Botón buscar -----
        item {
            Button(
                onClick = onBuscar,
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (estado.cargando) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Search, contentDescription = null)
                    Text("Buscar espacios disponibles", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        // ----- Resultados -----
        val resultados = estado.resultados
        if (resultados != null && resultados.isEmpty()) {
            item {
                Text(
                    "No hay espacios disponibles con esos filtros. Prueba quitando alguno.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(resultados.orEmpty(), key = { it.id }) { espacio ->
            TarjetaEspacio(espacio, onVerDisponibilidad, onSolicitar)
        }
    }
}

// Tarjeta de un espacio disponible
@Composable
private fun TarjetaEspacio(
    espacio: EspacioEntity,
    onVerDisponibilidad: (EspacioEntity) -> Unit,
    onSolicitar: (EspacioEntity) -> Unit,
) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(visibleState = visible, enter = fadeIn() + slideInVertically { it / 2 }) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(espacio.codigo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Zona ${espacio.zona} · ${espacio.capacidad} personas")
                Text(espacio.equipamiento(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    TextButton(onClick = { onVerDisponibilidad(espacio) }) { Text("Ver módulos") }
                    Button(onClick = { onSolicitar(espacio) }) { Text("Solicitar") }
                }
            }
        }
    }
}

// Campo de fecha que abre el calendario
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorFecha(fecha: LocalDate?, error: String?, onFecha: (LocalDate) -> Unit) {
    var abierto by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = fecha?.format(FORMATO_FECHA).orEmpty(),
        onValueChange = {},
        readOnly = true,
        label = { Text("Fecha") },
        placeholder = { Text("Toca el calendario") },
        trailingIcon = {
            IconButton(onClick = { abierto = true }) {
                Icon(Icons.Filled.DateRange, contentDescription = "Elegir fecha")
            }
        },
        isError = error != null,
        supportingText = { error?.let { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
    )

    if (abierto) {
        val estadoCalendario = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(onClick = {
                    estadoCalendario.selectedDateMillis?.let { millis ->
                        onFecha(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = estadoCalendario)
        }
    }
}

// ---------- Vista previa con datos falsos ----------

@Preview(showBackground = true)
@Composable
private fun BuscarEspaciosScreenPreview() {
    val estado = BusquedaUiState(
        moduloInicio = 3,
        horas = 2,
        capacidadTexto = "abc",
        errorFecha = "Selecciona una fecha",
        errorCapacidad = "Debe ser un número entero mayor a 0",
        resultados = listOf(
            EspacioEntity(1, "CTI-101", "CTI", 30, tieneProyector = true, tieneClimatizacion = true),
            EspacioEntity(2, "LAB-201", "Laboratorios", 20, tieneProyector = true, cantidadComputadores = 20, tieneClimatizacion = true),
        ),
    )
    TherionEspaciosTheme {
        BuscarEspaciosScreen(
            estado = estado,
            zonas = listOf("CTI", "Laboratorios", "Salas de reunión"),
            onCambiarFecha = {},
            onCambiarModulo = {},
            onCambiarHoras = {},
            onCambiarCapacidad = {},
            onCambiarZona = {},
            onAlternarEquipo = {},
            onBuscar = {},
            onVerDisponibilidad = {},
            onSolicitar = {},
        )
    }
}
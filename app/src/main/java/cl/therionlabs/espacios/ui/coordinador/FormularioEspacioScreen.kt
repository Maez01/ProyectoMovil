package cl.therionlabs.espacios.ui.coordinador

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.therionlabs.espacios.ui.theme.TherionEspaciosTheme

data class FormularioEspacioUiState(
    val esEdicion: Boolean = false,
    val codigo: String = "",
    val zona: String = "",
    val capacidad: String = "",
    val cantidadComputadores: String = "",
    val tieneProyector: Boolean = false,
    val tieneClimatizacion: Boolean = false,
    val errorCodigo: String? = null,
    val errorZona: String? = null,
    val errorCapacidad: String? = null,
    val errorComputadores: String? = null,
    val guardando: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioEspacioScreen(
    estado: FormularioEspacioUiState,
    onCodigoChange: (String) -> Unit,
    onZonaChange: (String) -> Unit,
    onCapacidadChange: (String) -> Unit,
    onComputadoresChange: (String) -> Unit,
    onProyectorChange: (Boolean) -> Unit,
    onClimatizacionChange: (Boolean) -> Unit,
    onGuardar: () -> Unit,
    onVolver: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (estado.esEdicion) "Editar espacio" else "Nuevo espacio",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CampoValidado(
                valor = estado.codigo,
                onCambio = onCodigoChange,
                etiqueta = "Código del espacio",
                icono = Icons.Filled.Edit,
                error = estado.errorCodigo,
            )
            CampoValidado(
                valor = estado.zona,
                onCambio = onZonaChange,
                etiqueta = "Zona (ej. CTI)",
                icono = Icons.Filled.LocationOn,
                error = estado.errorZona,
            )
            CampoValidado(
                valor = estado.capacidad,
                onCambio = onCapacidadChange,
                etiqueta = "Capacidad (personas)",
                icono = Icons.Filled.Person,
                error = estado.errorCapacidad,
                teclado = KeyboardType.Number,
            )

            Text("Equipamiento", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            CampoValidado(
                valor = estado.cantidadComputadores,
                onCambio = onComputadoresChange,
                etiqueta = "Cantidad de computadores (0 si no tiene)",
                icono = Icons.Filled.Build,
                error = estado.errorComputadores,
                teclado = KeyboardType.Number,
            )
            FilaInterruptor("Proyector", estado.tieneProyector, onProyectorChange)
            FilaInterruptor("Climatización", estado.tieneClimatizacion, onClimatizacionChange)

            Button(
                onClick = onGuardar,
                enabled = !estado.guardando,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp),
            ) {
                if (estado.guardando) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text("Guardar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CampoValidado(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    teclado: KeyboardType = KeyboardType.Text,
) {
    Column {
        OutlinedTextField(
            value = valor,
            onValueChange = onCambio,
            label = { Text(etiqueta) },
            leadingIcon = { Icon(icono, contentDescription = null) },
            trailingIcon = {
                if (error != null) {
                    Icon(Icons.Filled.Warning, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                }
            },
            isError = error != null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = teclado),
            modifier = Modifier.fillMaxWidth(),
        )
        AnimatedVisibility(visible = error != null) {
            Text(
                error.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp),
            )
        }
    }
}

@Composable
private fun FilaInterruptor(texto: String, activado: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(texto, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = activado, onCheckedChange = onCambio)
    }
}

// ---------- Vistas previas con datos falsos ----------

@Preview(showBackground = true, name = "Formulario vacío")
@Composable
private fun FormularioVacioPreview() {
    TherionEspaciosTheme {
        FormularioEspacioScreen(
            estado = FormularioEspacioUiState(),
            onCodigoChange = {}, onZonaChange = {}, onCapacidadChange = {}, onComputadoresChange = {},
            onProyectorChange = {}, onClimatizacionChange = {}, onGuardar = {}, onVolver = {},
        )
    }
}

@Preview(showBackground = true, name = "Formulario con errores")
@Composable
private fun FormularioConErroresPreview() {
    TherionEspaciosTheme {
        FormularioEspacioScreen(
            estado = FormularioEspacioUiState(
                codigo = "CTI-101",
                capacidad = "0",
                errorCodigo = "Ya existe un espacio con ese código",
                errorZona = "La zona es obligatoria",
                errorCapacidad = "La capacidad debe ser mayor a 0",
            ),
            onCodigoChange = {}, onZonaChange = {}, onCapacidadChange = {}, onComputadoresChange = {},
            onProyectorChange = {}, onClimatizacionChange = {}, onGuardar = {}, onVolver = {},
        )
    }
}


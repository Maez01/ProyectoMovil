package cl.therionlabs.espacios.ui.coordinador

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import cl.therionlabs.espacios.ui.theme.TherionEspaciosTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogoScreen(
    espacios: List<EspacioEntity>,
    busqueda: String,
    onBusquedaChange: (String) -> Unit,
    onAgregar: () -> Unit,
    onEditar: (EspacioEntity) -> Unit,
    onCambiarActivo: (EspacioEntity) -> Unit,
    onCerrarSesion: (() -> Unit)? = null,
    error: String? = null,
    onReintentar: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Catálogo de espacios", fontWeight = FontWeight.Bold) },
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
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAgregar,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Agregar espacio") },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = busqueda,
                onValueChange = onBusquedaChange,
                label = { Text("Buscar por código o zona") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (busqueda.isNotEmpty()) {
                        IconButton(onClick = { onBusquedaChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (error != null) {
                // No se pudo cargar la lista: se explica el motivo y se ofrece reintentar
                Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onReintentar) { Text("Reintentar") }
            } else if (espacios.isEmpty()) {
                Text(
                    "No hay espacios que coincidan con la búsqueda",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    // Espacio al final para que el botón "Agregar espacio" no tape la última tarjeta
                    contentPadding = PaddingValues(bottom = 88.dp),
                ) {
                    items(espacios, key = { it.id }) { espacio ->
                        TarjetaEspacioCatalogo(
                            espacio = espacio,
                            onEditar = onEditar,
                            onCambiarActivo = onCambiarActivo,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaEspacioCatalogo(
    espacio: EspacioEntity,
    onEditar: (EspacioEntity) -> Unit,
    onCambiarActivo: (EspacioEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(espacio.codigo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                EtiquetaActivo(activo = espacio.activo)
            }
            Text(
                "Zona ${espacio.zona} · ${espacio.capacidad} personas",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                espacio.equipamiento(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(onClick = { onEditar(espacio) }) { Text("Editar") }
                TextButton(onClick = { onCambiarActivo(espacio) }) {
                    Text(if (espacio.activo) "Desactivar" else "Activar")
                }
            }
        }
    }
}

@Composable
private fun EtiquetaActivo(activo: Boolean) {
    val fondo = if (activo) Color(0xFFDDF1E3) else Color(0xFFE4E9EF)
    val texto = if (activo) Color(0xFF17602F) else Color(0xFF2E3B4A)
    Surface(color = fondo, contentColor = texto, shape = RoundedCornerShape(50)) {
        Text(
            if (activo) "Activo" else "Inactivo",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

// ---------- Vista previa con datos falsos ----------

@Preview(showBackground = true)
@Composable
private fun CatalogoScreenPreview() {
    val espacios = listOf(
        EspacioEntity(1, "CTI-101", "CTI", 30, tieneProyector = true, tieneClimatizacion = true),
        EspacioEntity(2, "Lab CTI-2", "CTI", 24, tieneProyector = true, cantidadComputadores = 24, tieneClimatizacion = false),
        EspacioEntity(4, "A-201", "Edificio A", 25, tieneProyector = true, tieneClimatizacion = false, activo = false),
    )
    TherionEspaciosTheme {
        CatalogoScreen(
            espacios = espacios,
            busqueda = "",
            onBusquedaChange = {},
            onAgregar = {},
            onEditar = {},
            onCambiarActivo = {},
        )
    }
}


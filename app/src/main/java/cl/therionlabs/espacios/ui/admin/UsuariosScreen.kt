package cl.therionlabs.espacios.ui.admin

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.data.repository.GestionUsuariosRepository
import cl.therionlabs.espacios.domain.Rol

// Pestaña "Usuarios" del administrador conectada a su ViewModel
@Composable
fun UsuariosAdmin(repo: GestionUsuariosRepository, adminId: Long) {
    val vm: UsuariosViewModel = viewModel(factory = UsuariosViewModel.factory(repo, adminId))
    val estado by vm.estado.collectAsStateWithLifecycle()

    // Toast cada vez que llega un mensaje nuevo
    val context = LocalContext.current
    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.mensajeMostrado()
        }
    }

    UsuariosScreen(
        estado = estado,
        onCambiarFiltro = vm::cambiarFiltro,
        onNuevo = vm::nuevoUsuario,
        onEditar = vm::editarUsuario,
        onCambiarActivo = vm::cambiarActivo,
        onEliminar = vm::pedirEliminar,
        onReintentar = vm::cargar,
    )

    estado.formulario?.let { form ->
        DialogoUsuario(
            form = form,
            onNombreChange = vm::cambiarNombre,
            onCorreoChange = vm::cambiarCorreo,
            onClaveChange = vm::cambiarClave,
            onRolChange = vm::cambiarRol,
            onActivoChange = vm::cambiarActivoFormulario,
            onGuardar = vm::guardar,
            onCerrar = vm::cerrarFormulario,
        )
    }

    estado.porEliminar?.let { usuario ->
        AlertDialog(
            onDismissRequest = vm::cancelarEliminar,
            title = { Text("Eliminar usuario") },
            text = { Text("¿Seguro que quieres eliminar a ${usuario.nombre} (${usuario.correo})? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = vm::confirmarEliminar) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = vm::cancelarEliminar) { Text("Cancelar") } },
        )
    }
}

@Composable
fun UsuariosScreen(
    estado: UsuariosUiState,
    onCambiarFiltro: (Rol?) -> Unit,
    onNuevo: () -> Unit,
    onEditar: (UsuarioEntity) -> Unit,
    onCambiarActivo: (UsuarioEntity) -> Unit,
    onEliminar: (UsuarioEntity) -> Unit,
    onReintentar: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            // Filtros: Todos / Relator / Coordinador / Administrador
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = estado.filtroRol == null,
                    onClick = { onCambiarFiltro(null) },
                    label = { Text("Todos") },
                )
                Rol.entries.forEach { rol ->
                    FilterChip(
                        selected = estado.filtroRol == rol,
                        onClick = { onCambiarFiltro(rol) },
                        label = { Text(rol.etiqueta) },
                    )
                }
            }

            when {
                estado.cargando && estado.usuarios.isEmpty() ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }

                estado.error != null && estado.usuarios.isEmpty() ->
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(estado.error, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onReintentar) { Text("Reintentar") }
                    }

                estado.visibles.isEmpty() ->
                    Text(
                        "No hay usuarios con este filtro",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp),
                    )

                else ->
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(estado.visibles, key = { it.id }) { usuario ->
                            TarjetaUsuario(
                                usuario = usuario,
                                onEditar = { onEditar(usuario) },
                                onCambiarActivo = { onCambiarActivo(usuario) },
                                onEliminar = { onEliminar(usuario) },
                            )
                        }
                        // Espacio para que el botón + no tape la última tarjeta
                        item { Spacer(Modifier.height(80.dp)) }
                    }
            }
        }

        FloatingActionButton(
            onClick = onNuevo,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Nuevo usuario")
        }
    }
}

@Composable
private fun TarjetaUsuario(
    usuario: UsuarioEntity,
    onEditar: () -> Unit,
    onCambiarActivo: () -> Unit,
    onEliminar: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Person, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(usuario.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(usuario.correo, style = MaterialTheme.typography.bodySmall)
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        usuario.rol.etiqueta,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = usuario.activo, onCheckedChange = { onCambiarActivo() })
                Spacer(Modifier.width(8.dp))
                Text(
                    if (usuario.activo) "Activo" else "Inactivo",
                    color = if (usuario.activo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onEditar) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun DialogoUsuario(
    form: FormularioUsuario,
    onNombreChange: (String) -> Unit,
    onCorreoChange: (String) -> Unit,
    onClaveChange: (String) -> Unit,
    onRolChange: (Rol) -> Unit,
    onActivoChange: (Boolean) -> Unit,
    onGuardar: () -> Unit,
    onCerrar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!form.guardando) onCerrar() },
        title = { Text(if (form.esNuevo) "Nuevo usuario" else "Editar usuario") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = form.nombre,
                    onValueChange = onNombreChange,
                    label = { Text("Nombre") },
                    singleLine = true,
                    isError = form.errorNombre != null,
                    supportingText = { form.errorNombre?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.correo,
                    onValueChange = onCorreoChange,
                    label = { Text("Correo") },
                    singleLine = true,
                    isError = form.errorCorreo != null,
                    supportingText = { form.errorCorreo?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.clave,
                    onValueChange = onClaveChange,
                    label = { Text(if (form.esNuevo) "Contraseña" else "Nueva contraseña (opcional)") },
                    singleLine = true,
                    isError = form.errorClave != null,
                    supportingText = {
                        Text(form.errorClave ?: if (form.esNuevo) "Mínimo 6 caracteres" else "Déjala vacía para mantener la actual")
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Rol", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Rol.entries.forEach { rol ->
                        FilterChip(
                            selected = form.rol == rol,
                            onClick = { onRolChange(rol) },
                            label = { Text(rol.etiqueta) },
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cuenta activa", modifier = Modifier.weight(1f))
                    Switch(checked = form.activo, onCheckedChange = onActivoChange)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onGuardar, enabled = !form.guardando) {
                Text(if (form.guardando) "Guardando..." else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar, enabled = !form.guardando) { Text("Cancelar") }
        },
    )
}
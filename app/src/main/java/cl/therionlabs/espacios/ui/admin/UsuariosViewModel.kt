package cl.therionlabs.espacios.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.data.repository.DatosUsuario
import cl.therionlabs.espacios.data.repository.GestionUsuariosRepository
import cl.therionlabs.espacios.data.repository.Respuesta
import cl.therionlabs.espacios.domain.Rol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Datos del diálogo "Nuevo / Editar usuario"
data class FormularioUsuario(
    val id: Long? = null, // null = usuario nuevo
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val rol: Rol = Rol.RELATOR,
    val activo: Boolean = true,
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val errorClave: String? = null,
    val guardando: Boolean = false,
) {
    val esNuevo: Boolean get() = id == null
    val tieneErrores: Boolean get() = errorNombre != null || errorCorreo != null || errorClave != null
}

data class UsuariosUiState(
    val usuarios: List<UsuarioEntity> = emptyList(),
    val filtroRol: Rol? = null,                // null = todos
    val cargando: Boolean = false,
    val error: String? = null,
    val formulario: FormularioUsuario? = null, // null = diálogo cerrado
    val porEliminar: UsuarioEntity? = null,    // null = sin confirmación abierta
    val mensaje: String? = null,               // se muestra como Toast
) {
    val visibles: List<UsuarioEntity>
        get() = if (filtroRol == null) usuarios else usuarios.filter { it.rol == filtroRol }
}

private val FORMATO_CORREO = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
private const val LARGO_MINIMO_CLAVE = 6

class UsuariosViewModel(
    private val repo: GestionUsuariosRepository,
    private val adminId: Long, // el admin con sesión: no puede desactivarse ni eliminarse
) : ViewModel() {

    private val _estado = MutableStateFlow(UsuariosUiState())
    val estado: StateFlow<UsuariosUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    // ---------- Lista ----------

    fun cargar() {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            when (val r = repo.listar()) {
                is Respuesta.Exito -> _estado.update { it.copy(usuarios = r.dato, cargando = false) }
                is Respuesta.Error -> _estado.update { it.copy(cargando = false, error = r.mensaje) }
            }
        }
    }

    fun cambiarFiltro(rol: Rol?) {
        _estado.update { it.copy(filtroRol = rol) }
    }

    // ---------- Formulario (crear / editar) ----------

    fun nuevoUsuario() {
        _estado.update { it.copy(formulario = FormularioUsuario()) }
    }

    fun editarUsuario(usuario: UsuarioEntity) {
        _estado.update {
            it.copy(
                formulario = FormularioUsuario(
                    id = usuario.id,
                    nombre = usuario.nombre,
                    correo = usuario.correo,
                    rol = usuario.rol,
                    activo = usuario.activo,
                )
            )
        }
    }

    fun cerrarFormulario() {
        _estado.update { it.copy(formulario = null) }
    }

    // Al escribir se borra el error de ese campo
    fun cambiarNombre(texto: String) = editarFormulario { it.copy(nombre = texto, errorNombre = null) }

    fun cambiarCorreo(texto: String) = editarFormulario { it.copy(correo = texto, errorCorreo = null) }

    fun cambiarClave(texto: String) = editarFormulario { it.copy(clave = texto, errorClave = null) }

    fun cambiarRol(rol: Rol) = editarFormulario { it.copy(rol = rol) }

    fun cambiarActivoFormulario(activo: Boolean) = editarFormulario { it.copy(activo = activo) }

    private fun editarFormulario(cambio: (FormularioUsuario) -> FormularioUsuario) {
        _estado.update { e -> e.copy(formulario = e.formulario?.let(cambio)) }
    }

    fun guardar() {
        val form = validar(_estado.value.formulario ?: return)
        if (form.tieneErrores) {
            _estado.update { it.copy(formulario = form) }
            return
        }
        // El admin no puede quitarse a sí mismo el rol ni desactivar su propia cuenta
        if (form.id == adminId && (form.rol != Rol.ADMINISTRADOR || !form.activo)) {
            _estado.update { it.copy(mensaje = "No puedes quitarte el rol de administrador ni desactivar tu cuenta") }
            return
        }

        _estado.update { it.copy(formulario = form.copy(guardando = true)) }
        viewModelScope.launch {
            val datos = DatosUsuario(form.nombre, form.correo, form.clave, form.rol, form.activo)
            val resultado = if (form.id == null) repo.crear(datos) else repo.actualizar(form.id, datos)
            when (resultado) {
                is Respuesta.Exito -> {
                    val texto = if (form.esNuevo) "Usuario creado" else "Usuario actualizado"
                    _estado.update { it.copy(formulario = null, mensaje = texto) }
                    cargar()
                }
                // Ej: "Ya existe un usuario con el correo ..." (409 del backend)
                is Respuesta.Error ->
                    _estado.update { it.copy(formulario = form.copy(guardando = false), mensaje = resultado.mensaje) }
            }
        }
    }

    private fun validar(form: FormularioUsuario) = form.copy(
        errorNombre = if (form.nombre.isBlank()) "Ingresa el nombre" else null,
        errorCorreo = when {
            form.correo.isBlank() -> "Ingresa el correo"
            !FORMATO_CORREO.matches(form.correo.trim()) -> "El correo no es válido"
            else -> null
        },
        errorClave = when {
            form.esNuevo && form.clave.isBlank() -> "Ingresa una contraseña"
            form.clave.isNotBlank() && form.clave.length < LARGO_MINIMO_CLAVE ->
                "Debe tener al menos $LARGO_MINIMO_CLAVE caracteres"
            else -> null
        },
    )

    // ---------- Activar / desactivar ----------

    fun cambiarActivo(usuario: UsuarioEntity) {
        if (usuario.id == adminId) {
            _estado.update { it.copy(mensaje = "No puedes desactivar tu propia cuenta") }
            return
        }
        viewModelScope.launch {
            when (val r = repo.cambiarActivo(usuario.id, !usuario.activo)) {
                is Respuesta.Exito -> {
                    val actualizado = r.dato
                    _estado.update { e ->
                        e.copy(
                            usuarios = e.usuarios.map { u -> if (u.id == actualizado.id) actualizado else u },
                            mensaje = if (actualizado.activo) "Usuario activado" else "Usuario desactivado",
                        )
                    }
                }
                is Respuesta.Error -> _estado.update { it.copy(mensaje = r.mensaje) }
            }
        }
    }

    // ---------- Eliminar (con confirmación) ----------

    fun pedirEliminar(usuario: UsuarioEntity) {
        if (usuario.id == adminId) {
            _estado.update { it.copy(mensaje = "No puedes eliminar tu propia cuenta") }
            return
        }
        _estado.update { it.copy(porEliminar = usuario) }
    }

    fun cancelarEliminar() {
        _estado.update { it.copy(porEliminar = null) }
    }

    fun confirmarEliminar() {
        val usuario = _estado.value.porEliminar ?: return
        _estado.update { it.copy(porEliminar = null) }
        viewModelScope.launch {
            when (val r = repo.eliminar(usuario.id)) {
                is Respuesta.Exito -> _estado.update { e ->
                    e.copy(usuarios = e.usuarios.filterNot { u -> u.id == usuario.id }, mensaje = "Usuario eliminado")
                }
                is Respuesta.Error -> _estado.update { it.copy(mensaje = r.mensaje) }
            }
        }
    }

    fun mensajeMostrado() {
        _estado.update { it.copy(mensaje = null) }
    }

    companion object {
        fun factory(repo: GestionUsuariosRepository, adminId: Long) = viewModelFactory {
            initializer { UsuariosViewModel(repo, adminId) }
        }
    }
}
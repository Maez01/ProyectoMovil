package cl.therionlabs.espacios.ui.login


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.data.repository.ResultadoLogin
import cl.therionlabs.espacios.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val errorCorreo: String? = null,
    val errorContrasena: String? = null,
    val mensajeError: String? = null,
    val cargando: Boolean = false,
    val usuario: UsuarioEntity? = null,
)
private val FORMATO_CORREO = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
class LoginViewModel(private val repositorio: UsuarioRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun ingresar(correo: String, contrasena: String) {
        val errorCorreo = when {
            correo.isBlank() -> "Ingresa tu correo"
            !FORMATO_CORREO.matches(correo.trim()) -> "El correo no es válido"
            else -> null
        }
        val errorContrasena = if (contrasena.isBlank()) "Ingresa tu contraseña" else null

        _uiState.value = LoginUiState(errorCorreo = errorCorreo, errorContrasena = errorContrasena)
        if (errorCorreo != null || errorContrasena != null) return

        _uiState.update { it.copy(cargando = true) }
        viewModelScope.launch {
            when (val resultado = repositorio.iniciarSesion(correo, contrasena)) {
                is ResultadoLogin.Exito ->
                    _uiState.update { it.copy(cargando = false, usuario = resultado.usuario) }
                is ResultadoLogin.Error ->
                    _uiState.update { it.copy(cargando = false, mensajeError = resultado.mensaje) }
            }
        }
    }
    // Al volver a escribir en un campo se borra su error (y el mensaje general)
    fun correoCambiado() {
        _uiState.update { it.copy(errorCorreo = null, mensajeError = null) }
    }

    fun contrasenaCambiada() {
        _uiState.update { it.copy(errorContrasena = null, mensajeError = null) }
    }

    fun navegacionRealizada() {
        _uiState.update { it.copy(usuario = null) }
    }

    companion object {
        fun factory(repositorio: UsuarioRepository) = viewModelFactory {
            initializer { LoginViewModel(repositorio) }
        }
    }
}
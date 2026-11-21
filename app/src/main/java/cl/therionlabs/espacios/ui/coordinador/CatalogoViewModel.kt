package cl.therionlabs.espacios.ui.coordinador

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.repository.EspacioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CatalogoViewModel(private val repo: EspacioRepository) : ViewModel() {

    // Texto del buscador
    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    // Mensaje corto que la pantalla muestra como Toast
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    // Error al cargar la lista desde el backend (null = sin error)
    val error: StateFlow<String?> = repo.error

    // Vuelve a pedir la lista al backend (botón "Reintentar")
    fun reintentar() {
        repo.recargar()
    }

    // Une la lista de la BD con el texto: cada vez que cambia uno, se vuelve a filtrar
    val espacios: StateFlow<List<EspacioEntity>> =
        combine(repo.observarTodos(), _busqueda) { lista, texto ->
            val filtro = texto.trim()
            if (filtro.isEmpty()) {
                lista
            } else {
                lista.filter {
                    it.codigo.contains(filtro, ignoreCase = true) ||
                            it.zona.contains(filtro, ignoreCase = true)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun cambiarBusqueda(texto: String) {
        _busqueda.value = texto
    }

    fun cambiarActivo(espacio: EspacioEntity) {
        viewModelScope.launch {
            _mensaje.value = try {
                repo.cambiarActivo(espacio)
                if (espacio.activo) "${espacio.codigo} desactivado" else "${espacio.codigo} activado"
            } catch (e: Exception) {
                "No se pudo cambiar el estado de ${espacio.codigo}"
            }
        }
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    companion object {
        fun factory(repo: EspacioRepository) = viewModelFactory {
            initializer { CatalogoViewModel(repo) }
        }
    }
}

package cl.therionlabs.espacios.ui.coordinador

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.repository.EspacioRepository
import cl.therionlabs.espacios.data.repository.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// espacioId = null -> espacio nuevo; con id -> editar
class FormularioEspacioViewModel(
    private val repo: EspacioRepository,
    private val espacioId: Long?,
) : ViewModel() {

    private val _estado = MutableStateFlow(FormularioEspacioUiState(esEdicion = espacioId != null))
    val estado: StateFlow<FormularioEspacioUiState> = _estado.asStateFlow()

    // Pasa a true cuando se guardó bien, para que la navegación vuelva al catálogo
    private val _guardado = MutableStateFlow(false)
    val guardado: StateFlow<Boolean> = _guardado.asStateFlow()

    // Mensaje corto que la pantalla muestra como Toast
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    // Espacio original (solo al editar) para no perder su id ni su estado activo
    private var original: EspacioEntity? = null

    init {
        if (espacioId != null) {
            viewModelScope.launch {
                repo.obtenerPorId(espacioId)?.let { e ->
                    original = e
                    _estado.update {
                        it.copy(
                            codigo = e.codigo,
                            zona = e.zona,
                            capacidad = e.capacidad.toString(),
                            cantidadComputadores = e.cantidadComputadores.toString(),
                            tieneProyector = e.tieneProyector,
                            tieneClimatizacion = e.tieneClimatizacion,
                        )
                    }
                }
            }
        }
    }

    // ---------- Cambios de campos: al escribir se borra el error de ese campo ----------

    fun cambiarCodigo(texto: String) = _estado.update { it.copy(codigo = texto, errorCodigo = null) }

    fun cambiarZona(texto: String) = _estado.update { it.copy(zona = texto, errorZona = null) }

    fun cambiarCapacidad(texto: String) = _estado.update {
        it.copy(capacidad = texto.filter(Char::isDigit).take(3), errorCapacidad = null)
    }

    fun cambiarComputadores(texto: String) = _estado.update {
        it.copy(cantidadComputadores = texto.filter(Char::isDigit).take(3), errorComputadores = null)
    }

    fun cambiarProyector(valor: Boolean) = _estado.update { it.copy(tieneProyector = valor) }

    fun cambiarClimatizacion(valor: Boolean) = _estado.update { it.copy(tieneClimatizacion = valor) }

    // ---------- Guardar ----------

    fun guardar() {
        val e = _estado.value
        if (e.guardando) return

        val capacidad = e.capacidad.toIntOrNull()
        val computadores = if (e.cantidadComputadores.isBlank()) 0 else e.cantidadComputadores.toIntOrNull()

        val errorCodigo = if (e.codigo.isBlank()) "El código es obligatorio" else null
        val errorZona = if (e.zona.isBlank()) "La zona es obligatoria" else null
        val errorCapacidad = when {
            capacidad == null -> "Ingresa la capacidad"
            capacidad <= 0 -> "La capacidad debe ser mayor a 0"
            else -> null
        }
        val errorComputadores = if (computadores == null) "Ingresa un número válido" else null

        if (errorCodigo != null || errorZona != null || errorCapacidad != null ||
            capacidad == null || computadores == null
        ) {
            _estado.update {
                it.copy(
                    errorCodigo = errorCodigo,
                    errorZona = errorZona,
                    errorCapacidad = errorCapacidad,
                    errorComputadores = errorComputadores,
                )
            }
            _mensaje.value = "Revisa los campos marcados en rojo"
            return
        }

        val espacio = EspacioEntity(
            id = original?.id ?: 0L,
            codigo = e.codigo.trim(),
            zona = e.zona.trim(),
            capacidad = capacidad,
            tieneProyector = e.tieneProyector,
            cantidadComputadores = computadores,
            tieneClimatizacion = e.tieneClimatizacion,
            activo = original?.activo ?: true,
        )

        _estado.update { it.copy(guardando = true) }
        viewModelScope.launch {
            when (val r = repo.guardar(espacio)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(guardando = false) }
                    _mensaje.value = if (e.esEdicion) "Espacio actualizado" else "Espacio creado"
                    _guardado.value = true
                }
                is Resultado.Error -> {
                    _estado.update { it.copy(guardando = false, errorCodigo = r.mensaje) }
                    _mensaje.value = r.mensaje
                }
            }
        }
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    companion object {
        fun factory(repo: EspacioRepository, espacioId: Long?) = viewModelFactory {
            initializer { FormularioEspacioViewModel(repo, espacioId) }
        }
    }
}

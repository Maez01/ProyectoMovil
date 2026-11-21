package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.remote.ReservasApi
import cl.therionlabs.espacios.data.remote.dto.aDto
import cl.therionlabs.espacios.data.remote.dto.aEntidad
import cl.therionlabs.espacios.data.remote.mensajeDeError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

// Espacios desde reservas-service (antes: Room)
class EspacioRepository(private val api: ReservasApi) {

    // Cada vez que cambia este número se vuelve a pedir la lista al backend
    private val recargas = MutableStateFlow(0)

    // Último error al cargar la lista (null = sin error)
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Todos los espacios (activos e inactivos) para el catálogo del coordinador
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observarTodos(): Flow<List<EspacioEntity>> = recargas.flatMapLatest {
        flow {
            val lista = api.listarEspacios().map { it.aEntidad() }
            _error.value = null
            emit(lista)
        }.catch { e ->
            _error.value = mensajeDeError(e)
            emit(emptyList())
        }
    }

    fun recargar() {
        recargas.value++
    }

    suspend fun obtenerPorId(id: Long): EspacioEntity? =
        try {
            api.obtenerEspacio(id).aEntidad()
        } catch (e: Exception) {
            null
        }

    // Crea si es nuevo (id = 0) o actualiza si ya existe. El backend valida el código repetido
    suspend fun guardar(espacio: EspacioEntity): Resultado =
        try {
            if (espacio.id == 0L) {
                api.crearEspacio(espacio.aDto())
            } else {
                api.actualizarEspacio(espacio.id, espacio.aDto())
            }
            recargar()
            Resultado.Exito()
        } catch (e: Exception) {
            Resultado.Error(mensajeDeError(e))
        }

    // Si falla, la excepción sube y CatalogoViewModel muestra el mensaje de error
    suspend fun cambiarActivo(espacio: EspacioEntity) {
        api.cambiarActivoEspacio(espacio.id, !espacio.activo)
        recargar()
    }
}
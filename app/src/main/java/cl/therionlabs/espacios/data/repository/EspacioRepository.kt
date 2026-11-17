package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.local.dao.EspacioDao
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import kotlinx.coroutines.flow.Flow

class EspacioRepository(private val dao: EspacioDao) {

    // Todos los espacios (activos e inactivos) para el catálogo del coordinador
    fun observarTodos(): Flow<List<EspacioEntity>> = dao.observarTodos()

    suspend fun obtenerPorId(id: Long): EspacioEntity? = dao.obtenerPorId(id)

    // Inserta si es nuevo (id = 0) o actualiza si ya existe
    suspend fun guardar(espacio: EspacioEntity): Resultado {
        if (dao.contarPorCodigo(espacio.codigo, espacio.id) > 0) {
            return Resultado.Error("Ya existe un espacio con ese código")
        }
        if (espacio.id == 0L) dao.insertar(espacio) else dao.actualizar(espacio)
        return Resultado.Exito()
    }

    suspend fun cambiarActivo(espacio: EspacioEntity) {
        dao.actualizar(espacio.copy(activo = !espacio.activo))
    }
}

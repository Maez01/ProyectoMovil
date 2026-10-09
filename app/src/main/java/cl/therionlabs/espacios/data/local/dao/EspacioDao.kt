package cl.therionlabs.espacios.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EspacioDao {

    @Query("SELECT * FROM espacios WHERE activo = 1 ORDER BY zona, codigo")
    fun observarActivos(): Flow<List<EspacioEntity>>

    @Query("SELECT * FROM espacios ORDER BY zona, codigo")
    fun observarTodos(): Flow<List<EspacioEntity>>

    @Query("SELECT DISTINCT zona FROM espacios WHERE activo = 1 ORDER BY zona")
    fun observarZonas(): Flow<List<String>>

    @Query("SELECT * FROM espacios WHERE id = :id")
    suspend fun obtenerPorId(id: Long): EspacioEntity?

    @Query("SELECT COUNT(*) FROM espacios WHERE codigo = :codigo AND id != :excluirId")
    suspend fun contarPorCodigo(codigo: String, excluirId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(espacio: EspacioEntity): Long

    @Update
    suspend fun actualizar(espacio: EspacioEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodos(espacios: List<EspacioEntity>)
}
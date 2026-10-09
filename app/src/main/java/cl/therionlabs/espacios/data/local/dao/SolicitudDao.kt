package cl.therionlabs.espacios.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.local.entity.SolicitudEntity
import cl.therionlabs.espacios.domain.EstadoSolicitud
import kotlinx.coroutines.flow.Flow

@Dao
interface SolicitudDao {

    @Insert
    suspend fun insertar(solicitud: SolicitudEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodas(solicitudes: List<SolicitudEntity>)

    @Update
    suspend fun actualizar(solicitud: SolicitudEntity)

    @Update
    suspend fun actualizarTodas(solicitudes: List<SolicitudEntity>)

    @Query("SELECT * FROM solicitudes WHERE id = :id")
    suspend fun obtenerPorId(id: Long): SolicitudEntity?

    @Transaction
    @Query("SELECT * FROM solicitudes WHERE relatorId = :relatorId ORDER BY fecha, moduloInicio")
    fun observarPorRelator(relatorId: Long): Flow<List<SolicitudDetalle>>

    @Transaction
    @Query("SELECT * FROM solicitudes WHERE estado = :estado ORDER BY fecha, moduloInicio")
    fun observarPorEstado(estado: EstadoSolicitud): Flow<List<SolicitudDetalle>>

    @Transaction
    @Query("SELECT * FROM solicitudes ORDER BY fecha, moduloInicio")
    fun observarTodas(): Flow<List<SolicitudDetalle>>

    @Transaction
    @Query("SELECT * FROM solicitudes WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha, moduloInicio")
    fun observarEntreFechas(desde: String, hasta: String): Flow<List<SolicitudDetalle>>

    @Query("SELECT * FROM solicitudes WHERE espacioId = :espacioId AND fecha = :fecha")
    suspend fun obtenerPorEspacioYFecha(espacioId: Long, fecha: String): List<SolicitudEntity>

    @Query("SELECT * FROM solicitudes WHERE fecha = :fecha AND estado IN ('CONFIRMADA', 'EN_USO')")
    suspend fun obtenerOcupadasEnFecha(fecha: String): List<SolicitudEntity>

    @Query("SELECT * FROM solicitudes WHERE fecha = :fecha AND estado IN ('CONFIRMADA', 'EN_USO')")
    fun observarOcupadasEnFecha(fecha: String): Flow<List<SolicitudEntity>>
}


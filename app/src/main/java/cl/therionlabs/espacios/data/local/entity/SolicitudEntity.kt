package cl.therionlabs.espacios.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.ModulosHorarios

@Entity(tableName = "solicitudes",
        foreignKeys = [
            ForeignKey(entity = EspacioEntity::class, parentColumns = ["id"], childColumns = ["espacioId"]),
            ForeignKey(entity = UsuarioEntity::class, parentColumns = ["id"], childColumns = ["relatorId"]),
        ],
        indices = [Index("espacioId"), Index("relatorId"), Index("fecha")],
    )
data class SolicitudEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val espacioId: Long,
    val relatorId: Long,
    val fecha: String,
    val moduloInicio: Int,
    val moduloFin: Int,
    val actividad: String,
    val estado: EstadoSolicitud = EstadoSolicitud.PENDIENTE,
    val motivo: String? = null,
    val gestionadaPorId: Long? = null,
    val creadaEn: Long = System.currentTimeMillis(),
    val fotoAntes: String? = null,
    val fotoDespues: String? = null,
)

data class  SolicitudDetalle(
  @Embedded val solicitud: SolicitudEntity,
  @Relation(parentColumn = "espacioId", entityColumn = "id") val espacio: EspacioEntity,
  @Relation(parentColumn = "relatorId", entityColumn = "id") val relator: UsuarioEntity,
) {
    fun horario(): String = ModulosHorarios.rango(solicitud.moduloInicio, solicitud.moduloFin)
}
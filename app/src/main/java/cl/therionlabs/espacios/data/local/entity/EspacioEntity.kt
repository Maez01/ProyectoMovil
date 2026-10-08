package cl.therionlabs.espacios.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.therionlabs.espacios.domain.Rol

@Entity(tableName = "espacios" , indices = [Index(value = ["codigo"], unique = true)])
data class EspacioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val codigo: String,
    val zona: String,
    val capacidad: Int,
    val tieneProyector: Boolean,
    val cantidadComputadores: Int = 0,
    val tieneClimatizacion: Boolean,
    val activo: Boolean = true,
) {
    fun equipamiento(): String {
        val partes = buildList {
            if (tieneProyector) add("Proyector")
            if (cantidadComputadores > 0) add ("$cantidadComputadores PC")
            if (tieneClimatizacion) add ("Climatizacion")
        }
        return if (partes.isEmpty()) "Sin equipamiento" else partes.joinToString(", ")
    }
}
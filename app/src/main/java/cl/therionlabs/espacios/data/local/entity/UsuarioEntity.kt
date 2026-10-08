package cl.therionlabs.espacios.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.therionlabs.espacios.domain.Rol

@Entity(tableName = "usuarios" , indices = [Index(value = ["correo"], unique = true)])
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val correo: String,
    val contrasena: String,
    val rol: Rol,
    val activo: Boolean = true,
)
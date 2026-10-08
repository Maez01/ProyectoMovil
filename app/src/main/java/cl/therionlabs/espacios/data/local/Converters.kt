package cl.therionlabs.espacios.data.local

import androidx.room.TypeConverter
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.Rol

class Converters {
    @TypeConverter fun rolATexto(rol: Rol): String = rol.name
    @TypeConverter fun textoARol(valor: String): Rol = Rol.valueOf(valor)
    @TypeConverter fun estadoATexto(estado: EstadoSolicitud): String = estado.name
    @TypeConverter fun textoAEstado(valor: String): EstadoSolicitud = EstadoSolicitud.valueOf(valor)
}
package cl.therionlabs.espacios.data.local

import androidx.room.withTransaction
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.local.entity.SolicitudEntity
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.Rol
import java.time.DayOfWeek
import java.time.LocalDate

object DatosSemilla {

    suspend fun poblarSiVacia(db: AppDatabase) {
        if (db.usuarioDao().contar() > 0) return
        db.withTransaction {
            db.usuarioDao().insertarTodos(usuarios())
            db.espacioDao().insertarTodos(espacios())
            db.solicitudDao().insertarTodas(solicitudes())
        }
    }

    private fun usuarios() = listOf(
        UsuarioEntity(1, "Administrador Demo", "admin@therionlabs.cl", "admin123", Rol.ADMINISTRADOR),
        UsuarioEntity(2, "Coordinador Demo", "coordinador@therionlabs.cl", "coord123", Rol.COORDINADOR),
        UsuarioEntity(3, "Relator Demo Uno", "relator1@therionlabs.cl", "relator123", Rol.RELATOR),
        UsuarioEntity(4, "Relator Demo Dos", "relator2@therionlabs.cl", "relator123", Rol.RELATOR),
        UsuarioEntity(5, "Relator Demo Tres", "relator3@therionlabs.cl", "relator123", Rol.RELATOR),
        UsuarioEntity(6, "Relator Inactivo", "inactivo@therionlabs.cl", "relator123", Rol.RELATOR, activo = false),
    )

    private fun espacios() = listOf(
        EspacioEntity(1, "CTI-101", "CTI", 30, tieneProyector = true, tieneClimatizacion = true),
        EspacioEntity(2, "Lab CTI-2", "CTI", 24, tieneProyector = true, cantidadComputadores = 24, tieneClimatizacion = false),
        EspacioEntity(3, "CTI-Multiuso", "CTI", 60, tieneProyector = false, tieneClimatizacion = true),
        EspacioEntity(4, "A-201", "Edificio A", 25, tieneProyector = true, tieneClimatizacion = false),
        EspacioEntity(5, "A-Lab3", "Edificio A", 20, tieneProyector = true, cantidadComputadores = 20, tieneClimatizacion = true),
        EspacioEntity(6, "B-Auditorio", "Edificio B", 80, tieneProyector = true, tieneClimatizacion = true),
    )

    private fun solicitudes(): List<SolicitudEntity> {
        val hoy = LocalDate.now()
        val d1 = diaHabil(hoy.plusDays(14))
        val d2 = diaHabil(d1.plusDays(2))
        val d3 = diaHabil(d1.plusDays(4))
        return listOf(
            SolicitudEntity(1, 1, 3, d1.toString(), 3, 5, "Excel Avanzado"),
            SolicitudEntity(2, 1, 4, d1.toString(), 4, 5, "Inducción"),
            SolicitudEntity(3, 1, 5, d1.toString(), 3, 4, "Taller PLC"),
            SolicitudEntity(4, 2, 3, d2.toString(), 7, 8, "Taller de Seguridad", EstadoSolicitud.CONFIRMADA, gestionadaPorId = 2),
            SolicitudEntity(5, 3, 4, d3.toString(), 11, 12, "Liderazgo", EstadoSolicitud.CONFIRMADA, gestionadaPorId = 2),
            SolicitudEntity(6, 2, 5, d2.toString(), 1, 2, "Primeros Auxilios", EstadoSolicitud.RECHAZADA, motivo = "Espacio en mantención", gestionadaPorId = 1),
            SolicitudEntity(7, 6, 3, d3.toString(), 13, 16, "Charla de Inducción"),
            SolicitudEntity(8, 4, 3, hoy.toString(), 13, 14, "Prueba confirmación de uso", EstadoSolicitud.CONFIRMADA, gestionadaPorId = 2),
        )
    }

    private fun diaHabil(fecha: LocalDate): LocalDate =
        if (fecha.dayOfWeek == DayOfWeek.SUNDAY) fecha.plusDays(1) else fecha
}


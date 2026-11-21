package cl.therionlabs.espacios.data.remote.dto

import cl.therionlabs.espacios.data.local.entity.EspacioEntity

// Mismo formato JSON que la entidad Espacio de reservas-service
data class EspacioDto(
    val id: Long?,
    val codigo: String,
    val zona: String,
    val capacidad: Int,
    val tieneProyector: Boolean,
    val cantidadComputadores: Int,
    val tieneClimatizacion: Boolean,
    val activo: Boolean,
)

// Del backend a la app (la UI sigue usando EspacioEntity)
fun EspacioDto.aEntidad() = EspacioEntity(
    id = id ?: 0L,
    codigo = codigo,
    zona = zona,
    capacidad = capacidad,
    tieneProyector = tieneProyector,
    cantidadComputadores = cantidadComputadores,
    tieneClimatizacion = tieneClimatizacion,
    activo = activo,
)

// De la app al backend (id null = espacio nuevo)
fun EspacioEntity.aDto() = EspacioDto(
    id = id.takeIf { it > 0 },
    codigo = codigo,
    zona = zona,
    capacidad = capacidad,
    tieneProyector = tieneProyector,
    cantidadComputadores = cantidadComputadores,
    tieneClimatizacion = tieneClimatizacion,
    activo = activo,
)
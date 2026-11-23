package cl.therionlabs.espacios.data.remote.dto

// Solo los campos que usa la app. Ej: {"date": "2026-12-25", "localName": "Navidad", ...}
data class FeriadoDto(
    val date: String,
    val localName: String,
)
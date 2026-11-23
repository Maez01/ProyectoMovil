package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.remote.FeriadosApi
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException

// Feriados de Chile desde la API externa Nager.Date.
// Se guardan por año para no pedirlos de nuevo cada vez que se cambia de mes.
class FeriadoRepository(private val api: FeriadosApi) {

    private val cache = mutableMapOf<Int, Map<LocalDate, String>>()

    // Fecha -> nombre del feriado. Si no hay conexión devuelve un mapa vacío
    // (el calendario sigue funcionando, solo que sin marcar feriados)
    suspend fun feriadosDe(anio: Int): Map<LocalDate, String> {
        cache[anio]?.let { return it }
        return try {
            val feriados = api.feriados(anio)
                .mapNotNull { dto ->
                    runCatching { LocalDate.parse(dto.date) }.getOrNull()?.let { fecha -> fecha to dto.localName }
                }
                .toMap()
            cache[anio] = feriados
            feriados
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyMap()
        }
    }
}
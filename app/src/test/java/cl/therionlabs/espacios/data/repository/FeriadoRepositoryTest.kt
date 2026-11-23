package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.remote.FeriadosApi
import cl.therionlabs.espacios.data.remote.dto.FeriadoDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class FeriadoRepositoryTest {

    private val api = mockk<FeriadosApi>()
    private val repo = FeriadoRepository(api)

    @Test
    fun feriados_seConviertenAMapaPorFecha() = runTest {
        coEvery { api.feriados(2026) } returns listOf(
            FeriadoDto("2026-09-18", "Independencia Nacional"),
            FeriadoDto("2026-12-25", "Navidad"),
            FeriadoDto("fecha-mala", "Se ignora"),
        )

        val feriados = repo.feriadosDe(2026)

        assertEquals(2, feriados.size)
        assertEquals("Navidad", feriados[LocalDate.of(2026, 12, 25)])
    }

    @Test
    fun feriados_seGuardanYNoSePidenDosVeces() = runTest {
        coEvery { api.feriados(2026) } returns listOf(FeriadoDto("2026-12-25", "Navidad"))

        repo.feriadosDe(2026)
        repo.feriadosDe(2026)

        coVerify(exactly = 1) { api.feriados(2026) }
    }

    @Test
    fun sinConexion_devuelveVacioYReintentaDespues() = runTest {
        coEvery { api.feriados(2026) } throws IOException("sin red")

        assertTrue(repo.feriadosDe(2026).isEmpty())
        repo.feriadosDe(2026)

        // Un error no se guarda: la próxima vez vuelve a intentar
        coVerify(exactly = 2) { api.feriados(2026) }
    }
}
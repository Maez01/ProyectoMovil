package cl.therionlabs.espacios.ui.calendario

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.TherionApp

// Pestaña "Calendario" del administrador y del coordinador: vista semanal o mensual
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarioReservas(repo: GestionSolicitudesRepository) {
    var vistaMensual by rememberSaveable { mutableStateOf(false) }
    // Repositorio de feriados (API externa), tomado del contenedor de la app
    val feriadoRepo = (LocalContext.current.applicationContext as TherionApp).container.feriadoRepository

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            SegmentedButton(
                selected = !vistaMensual,
                onClick = { vistaMensual = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            ) { Text("Semana") }
            SegmentedButton(
                selected = vistaMensual,
                onClick = { vistaMensual = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            ) { Text("Mes") }
        }

        if (vistaMensual) {
            val vm: CalendarioMensualViewModel = viewModel(factory = CalendarioMensualViewModel.factory(repo, feriadoRepo))
            val estado by vm.estado.collectAsStateWithLifecycle()
            CalendarioMensualScreen(
                estado = estado,
                onAnterior = vm::mesAnterior,
                onSiguiente = vm::mesSiguiente,
                onHoy = vm::irAHoy,
                onSeleccionarDia = vm::seleccionarDia,
            )
        } else {
            val vm: CalendarioViewModel = viewModel(factory = CalendarioViewModel.factory(repo))
            val estado by vm.estado.collectAsStateWithLifecycle()
            CalendarioSemanalScreen(
                estado = estado,
                onAnterior = vm::semanaAnterior,
                onSiguiente = vm::semanaSiguiente,
                onHoy = vm::irAHoy,
            )
        }
    }
}
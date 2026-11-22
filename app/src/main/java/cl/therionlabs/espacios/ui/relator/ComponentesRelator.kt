package cl.therionlabs.espacios.ui.relator

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.ui.theme.GrisFondo
import cl.therionlabs.espacios.ui.theme.TextoOscuro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

// Formato para mostrar fechas: "lunes 02/11/2026"
val FORMATO_FECHA: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", Locale.forLanguageTag("es-CL"))

// Colores de estado en tonos claros que combinan con el azul y amarillo Duoc del tema
val ColorLibre = Color(0xFFD7F2DF)      // verde claro
val ColorOcupado = Color(0xFFF9DEDC)    // rojo claro

// Mensaje de error con ícono que aparece y desaparece animado
@Composable
fun MensajeError(error: String?) {
    AnimatedVisibility(
        visible = error != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
            )
            Text(
                error.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

// Color de fondo según el estado de la solicitud
fun colorEstado(estado: EstadoSolicitud): Color = when (estado) {
    EstadoSolicitud.PENDIENTE -> Color(0xFFFFF1CC)                          // amarillo claro
    EstadoSolicitud.CONFIRMADA -> Color(0xFFD6E4F5)                         // azul claro
    EstadoSolicitud.EN_USO -> ColorLibre                                    // verde claro
    EstadoSolicitud.RECHAZADA, EstadoSolicitud.EN_CONFLICTO -> ColorOcupado // rojo claro
    EstadoSolicitud.NO_UTILIZADA, EstadoSolicitud.CANCELADA -> Color(0xFFE6E8EC) // gris
    EstadoSolicitud.CANCELACION_SOLICITADA -> Color(0xFFFFE0B2)          // naranjo claro
}

// Etiqueta pequeña con el nombre del estado
@Composable
fun EtiquetaEstado(estado: EstadoSolicitud) {
    Surface(color = colorEstado(estado), shape = RoundedCornerShape(8.dp)) {
        Text(
            estado.etiqueta,
            color = TextoOscuro,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

// Miniatura de una foto de la reserva. La imagen se descarga del servidor con "cargar";
// si la reserva no tiene foto muestra un recuadro gris
@Composable
fun MiniaturaFoto(titulo: String, foto: String?, cargar: suspend () -> ByteArray?) {
    var fallo by remember(foto) { mutableStateOf(false) }
    val imagen by produceState<ImageBitmap?>(initialValue = null, foto) {
        if (foto != null) {
            value = cargar()?.let { decodificarMiniatura(it) }
            fallo = value == null
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(GrisFondo),
            contentAlignment = Alignment.Center,
        ) {
            val actual = imagen
            if (actual != null) {
                Image(
                    bitmap = actual,
                    contentDescription = titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    when {
                        foto == null -> "Sin foto"
                        fallo -> "No disponible"
                        else -> "Cargando…"
                    },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Text(titulo, style = MaterialTheme.typography.labelMedium)
    }
}

// Reduce la foto y la decodifica en un hilo de fondo, para no congelar la pantalla (RNF07)
private suspend fun decodificarMiniatura(bytes: ByteArray): ImageBitmap? = withContext(Dispatchers.Default) {
    val opciones = BitmapFactory.Options().apply { inSampleSize = 8 }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opciones)?.asImageBitmap()
}
package cl.therionlabs.espacios.data.local

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

//Momento en el que se va a tomar la foto
enum class MomentoFoto(val sufijo: String) {
    ANTES("antes"),
    DESPUES("despues"),
}


object AlmacenFotos {

    private const val CARPETA = "fotos"

    //Crea un archivo para guardar la foto
    fun crearArchivo(context: Context, solicitudId: Long, momento: MomentoFoto): File {
        val carpeta = File(context.filesDir, CARPETA).apply { mkdirs() }
        return File(carpeta, "reserva_${solicitudId}_${momento.sufijo}.jpg")
    }


    fun uriPara(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
}
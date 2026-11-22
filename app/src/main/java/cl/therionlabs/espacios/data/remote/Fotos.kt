package cl.therionlabs.espacios.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

// Convierte la foto de la cámara en el campo "foto" que espera el backend
fun File.comoParteFoto(): MultipartBody.Part =
    MultipartBody.Part.createFormData(
        "foto",
        name,
        asRequestBody("image/jpeg".toMediaType()),
    )
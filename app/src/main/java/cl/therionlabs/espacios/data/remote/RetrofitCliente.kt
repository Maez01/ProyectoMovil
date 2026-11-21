package cl.therionlabs.espacios.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitCliente {

    // Agrega "Authorization: Bearer <token>" a cada petición si hay sesión
    private val http = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val token = SesionApi.token
            val pedido = if (token != null) {
                chain.request().newBuilder().header("Authorization", "Bearer $token").build()
            } else {
                chain.request()
            }
            chain.proceed(pedido)
        }
        // Muestra en Logcat cada petición y respuesta (filtrar por "okhttp")
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .build()

    val reservasApi: ReservasApi = Retrofit.Builder()
        .baseUrl(ApiConfig.URL_RESERVAS)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ReservasApi::class.java)

    val usuariosApi: UsuariosApi = Retrofit.Builder()
        .baseUrl(ApiConfig.URL_USUARIOS)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(UsuariosApi::class.java)
}
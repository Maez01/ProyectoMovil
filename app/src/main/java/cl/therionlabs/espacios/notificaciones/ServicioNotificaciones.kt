package cl.therionlabs.espacios.notificaciones

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

// Firebase llama a esta clase cuando llega una notificación con la app abierta.
// Con la app cerrada o en segundo plano, Android la muestra solo (en el canal "reservas").
class ServicioNotificaciones : FirebaseMessagingService() {

    override fun onMessageReceived(mensaje: RemoteMessage) {
        val titulo = mensaje.notification?.title ?: mensaje.data["titulo"] ?: return
        val cuerpo = mensaje.notification?.body ?: mensaje.data["cuerpo"].orEmpty()
        Notificaciones.mostrar(this, titulo, cuerpo)
    }

    // Usamos temas (relator-3...), así que no hace falta enviar este token al backend
    override fun onNewToken(token: String) {}
}
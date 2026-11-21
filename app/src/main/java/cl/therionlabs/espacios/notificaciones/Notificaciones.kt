package cl.therionlabs.espacios.notificaciones

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.therionlabs.espacios.MainActivity
import cl.therionlabs.espacios.domain.Rol
import com.google.firebase.messaging.FirebaseMessaging

// Todo lo de notificaciones en un solo lugar: canal, mostrar y suscripción a temas
object Notificaciones {

    const val CANAL = "reservas"

    // Tema al que el backend envía los avisos de un relator: "relator-3", "relator-4"...
    fun temaDe(usuarioId: Long) = "relator-$usuarioId"

    // El canal se crea una vez (si ya existe, Android lo ignora)
    fun crearCanal(context: Context) {
        val canal = NotificationChannel(CANAL, "Reservas", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisos sobre tus solicitudes y reservas"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    @SuppressLint("MissingPermission") // el permiso se revisa justo antes
    fun mostrar(context: Context, titulo: String, cuerpo: String) {
        val sinPermiso = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        if (sinPermiso) return

        crearCanal(context)
        // Al tocar la notificación se abre la app
        val abrirApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(abrirApp)
            .build()
        NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notificacion)
    }

    // Al iniciar sesión: solo los relatores reciben avisos de sus reservas
    fun suscribir(usuarioId: Long, rol: Rol) {
        if (rol == Rol.RELATOR) {
            FirebaseMessaging.getInstance().subscribeToTopic(temaDe(usuarioId))
        }
    }

    // Al cerrar sesión: deja de recibir avisos de ese usuario en este celular
    fun desuscribir(usuarioId: Long) {
        FirebaseMessaging.getInstance().unsubscribeFromTopic(temaDe(usuarioId))
    }
}
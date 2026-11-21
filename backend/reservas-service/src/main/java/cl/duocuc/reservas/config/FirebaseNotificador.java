package cl.duocuc.reservas.config;

import cl.duocuc.reservas.service.Notificador;
import com.google.api.core.ApiFutureCallback;
import com.google.api.core.ApiFutures;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.AndroidNotification;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Implementación real: envía la notificación a un tema de Firebase Cloud Messaging
public class FirebaseNotificador implements Notificador {

    private static final Logger log = LoggerFactory.getLogger(FirebaseNotificador.class);

    private final FirebaseMessaging mensajeria;

    public FirebaseNotificador(FirebaseMessaging mensajeria) {
        this.mensajeria = mensajeria;
    }

    @Override
    public void enviar(String tema, String titulo, String cuerpo) {
        Message mensaje = Message.builder()
                .setTopic(tema)
                .setNotification(Notification.builder().setTitle(titulo).setBody(cuerpo).build())
                // Prioridad alta: Android la entrega al tiro aunque el celular esté en reposo
                .setAndroidConfig(AndroidConfig.builder()
                        .setPriority(AndroidConfig.Priority.HIGH)
                        .setNotification(AndroidNotification.builder().setChannelId("reservas").build())
                        .build())
                .build();

        // Asíncrono: no frena la respuesta al coordinador. Si falla, solo queda en el log
        ApiFutures.addCallback(mensajeria.sendAsync(mensaje), new ApiFutureCallback<>() {
            @Override
            public void onSuccess(String id) {
                log.info("Notificación enviada a {}: {}", tema, titulo);
            }

            @Override
            public void onFailure(Throwable error) {
                log.warn("No se pudo enviar la notificación a {}: {}", tema, error.getMessage());
            }
        }, MoreExecutors.directExecutor());
    }
}
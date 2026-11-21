package cl.duocuc.reservas.config;

import cl.duocuc.reservas.service.Notificador;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    // Con la clave: notificaciones reales. Sin la clave (ej. un compañero sin el archivo):
    // el service funciona igual y los avisos solo se escriben en el log.
    @Bean
    public Notificador notificador(@Value("${app.firebase.credenciales:}") String rutaClave) throws IOException {
        if (rutaClave.isBlank() || !Files.isRegularFile(Path.of(rutaClave))) {
            log.warn("Notificaciones desactivadas: falta la clave de Firebase (variable FIREBASE_CREDENCIALES)");
            return (tema, titulo, cuerpo) -> log.info("[sin Firebase] {} -> {}: {}", tema, titulo, cuerpo);
        }
        try (InputStream clave = new FileInputStream(rutaClave)) {
            FirebaseOptions opciones = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(clave))
                    .build();
            FirebaseApp app = FirebaseApp.getApps().isEmpty()
                    ? FirebaseApp.initializeApp(opciones)
                    : FirebaseApp.getInstance();
            log.info("Notificaciones con Firebase activadas");
            return new FirebaseNotificador(FirebaseMessaging.getInstance(app));
        }
    }
}
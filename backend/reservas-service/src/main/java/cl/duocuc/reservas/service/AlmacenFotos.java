package cl.duocuc.reservas.service;

import cl.duocuc.reservas.exception.ReglaNegocioException;
import cl.duocuc.reservas.exception.RecursoNoEncontradoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;

// Guarda las fotos de inicio y término en una carpeta del servidor.
// En la BD solo queda el nombre del archivo, no la imagen.
@Service
public class AlmacenFotos {

    private static final Set<String> TIPOS_PERMITIDOS = Set.of("image/jpeg", "image/png");

    private final Path carpeta;

    public AlmacenFotos(@Value("${app.fotos.carpeta:fotos}") String carpeta) throws IOException {
        this.carpeta = Path.of(carpeta).toAbsolutePath();
        Files.createDirectories(this.carpeta);
    }

    // Devuelve el nombre con que quedó guardada: "solicitud-7-antes.jpg"
    public String guardar(MultipartFile foto, Long solicitudId, String momento) {
        if (foto == null || foto.isEmpty()) {
            throw new ReglaNegocioException("Debes adjuntar la foto de la sala");
        }
        String tipo = foto.getContentType();
        if (tipo == null || !TIPOS_PERMITIDOS.contains(tipo)) {
            throw new ReglaNegocioException("La foto debe ser JPG o PNG");
        }
        String extension = tipo.equals("image/png") ? ".png" : ".jpg";
        String nombre = "solicitud-" + solicitudId + "-" + momento + extension;

        try (InputStream datos = foto.getInputStream()) {
            Files.copy(datos, carpeta.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la foto", e);
        }
        return nombre;
    }

    // Devuelve la foto guardada para enviarla al celular
    public Resource leer(String nombre) {
        Path archivo = carpeta.resolve(nombre).normalize();
        if (!archivo.startsWith(carpeta) || !Files.isRegularFile(archivo)) {
            throw new RecursoNoEncontradoException("No se encontró la foto " + nombre);
        }
        return new FileSystemResource(archivo);
    }
}
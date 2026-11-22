package cl.duocuc.reservas.service;

import cl.duocuc.reservas.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AlmacenFotosTest {

    // JUnit crea una carpeta temporal para cada prueba y la borra al terminar
    @TempDir
    Path carpeta;

    @Test
    void guardaLaFotoConElNombreDeLaSolicitud() throws IOException {
        AlmacenFotos almacen = new AlmacenFotos(carpeta.toString());
        MockMultipartFile foto = new MockMultipartFile("foto", "IMG_2045.jpg", "image/jpeg", new byte[]{1, 2, 3});

        String nombre = almacen.guardar(foto, 7L, "antes");

        assertEquals("solicitud-7-antes.jpg", nombre);
        assertArrayEquals(new byte[]{1, 2, 3}, Files.readAllBytes(carpeta.resolve(nombre)));
    }

    @Test
    void rechazaArchivosQueNoSonImagen() throws IOException {
        AlmacenFotos almacen = new AlmacenFotos(carpeta.toString());
        MockMultipartFile pdf = new MockMultipartFile("foto", "doc.pdf", "application/pdf", new byte[]{1});

        assertThrows(ReglaNegocioException.class, () -> almacen.guardar(pdf, 7L, "antes"));
    }

    @Test
    void rechazaFotoVacia() throws IOException {
        AlmacenFotos almacen = new AlmacenFotos(carpeta.toString());
        MockMultipartFile vacia = new MockMultipartFile("foto", "sala.jpg", "image/jpeg", new byte[0]);

        assertThrows(ReglaNegocioException.class, () -> almacen.guardar(vacia, 7L, "antes"));
    }
}
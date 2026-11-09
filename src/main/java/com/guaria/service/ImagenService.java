package com.guaria.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Guarda las fotos que se suben desde el panel. Si Firebase está habilitado
 * las sube a Firebase Storage; si no, las guarda en la carpeta local
 * "uploads" y se publican en /uploads/**.
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class ImagenService {

    private static final Logger log = LoggerFactory.getLogger(ImagenService.class);

    /* Formatos permitidos y su extensión */
    private static final Map<String, String> TIPOS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif");

    private final ObjectProvider<FirebaseStorageService> firebase;

    @Value("${guaria.imagenes.carpeta:uploads}")
    private String carpetaBase;

    @Value("${guaria.imagenes.tamano-maximo-kb:2048}")
    private long tamanoMaximoKb;

    public ImagenService(ObjectProvider<FirebaseStorageService> firebase) {
        this.firebase = firebase;
    }

    public long getTamanoMaximoKb() {
        return tamanoMaximoKb;
    }

    /* Un archivo vacío significa que no se eligió ninguna foto */
    public boolean tieneArchivo(MultipartFile archivo) {
        return archivo != null && !archivo.isEmpty();
    }

    /*
     * Revisa el archivo y devuelve el código del mensaje de error, o null si
     * se puede guardar.
     */
    public String validar(MultipartFile archivo) {
        if (!tieneArchivo(archivo)) {
            return null;
        }
        String tipo = archivo.getContentType() == null ? "" : archivo.getContentType().toLowerCase(Locale.ROOT);
        if (!TIPOS.containsKey(tipo)) {
            return "imagen.error.tipo";
        }
        if (archivo.getSize() > tamanoMaximoKb * 1024) {
            return "imagen.error.tamano";
        }
        return null;
    }

    /* Guarda la foto y devuelve la dirección con la que se muestra */
    public String guardar(MultipartFile archivo, String carpeta, Integer id) throws IOException {
        String tipo = archivo.getContentType() == null ? "" : archivo.getContentType().toLowerCase(Locale.ROOT);
        String extension = TIPOS.getOrDefault(tipo, ".jpg");
        String nombre = String.format("img%014d-%s%s", id == null ? 0 : id,
                UUID.randomUUID().toString().substring(0, 8), extension);

        FirebaseStorageService servicioFirebase = firebase.getIfAvailable();
        if (servicioFirebase != null) {
            return servicioFirebase.uploadImage(archivo, carpeta, nombre);
        }

        Path destino = Paths.get(carpetaBase, carpeta).toAbsolutePath().normalize();
        Files.createDirectories(destino);
        try (InputStream entrada = archivo.getInputStream()) {
            Files.copy(entrada, destino.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        }
        log.info("Foto guardada en {}", destino.resolve(nombre));
        return "/uploads/" + carpeta + "/" + nombre;
    }
}

package com.guaria.service;

import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/*
 * Sube las fotos a Firebase Storage. Igual que en el proyecto de la tienda,
 * pero solo se crea si firebase.habilitado=true.
 */
@Service
@ConditionalOnProperty(name = "firebase.habilitado", havingValue = "true")
public class FirebaseStorageService {

    @Value("${firebase.bucket.name}")
    private String bucketName;

    @Value("${firebase.storage.path}")
    private String storagePath;

    private final Storage storage;

    public FirebaseStorageService(Storage storage) {
        this.storage = storage;
    }

    /* Sube el archivo y devuelve una URL firmada que vence en 5 años */
    public String uploadImage(MultipartFile archivo, String carpeta, String nombreArchivo) throws IOException {
        BlobId blobId = BlobId.of(bucketName, storagePath + "/" + carpeta + "/" + nombreArchivo);
        String tipo = archivo.getContentType();
        BlobInfo blobInfo = BlobInfo.newBuilder(blobId).setContentType(tipo != null ? tipo : "media").build();
        storage.create(blobInfo, archivo.getBytes());
        return storage.signUrl(blobInfo, 1825, TimeUnit.DAYS).toString();
    }
}

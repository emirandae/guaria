package com.guaria.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envía los correos de la tienda: verificación de la cuenta (HU-06),
 * recuperación de la contraseña (HU-07) y aviso de favoritos que vuelven a
 * tener stock (HU-13).
 *
 * Si el correo no está configurado (guaria.correo.habilitado=false) el mensaje
 * se escribe en el log y el método devuelve false, para que la pantalla
 * muestre el enlace en modo demostración.
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class CorreoService {

    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);

    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${guaria.correo.habilitado:false}")
    private boolean habilitado;

    @Value("${guaria.correo.remitente:no-responder@guaria.cr}")
    private String remitente;

    public CorreoService(ObjectProvider<JavaMailSender> mailSender) {
        this.mailSender = mailSender;
    }

    /* Devuelve true si el correo salió */
    public boolean enviar(String para, String asunto, String texto) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (!habilitado || sender == null) {
            log.info("[Correo en modo demostración] Para: {} | Asunto: {}\n{}", para, asunto, texto);
            return false;
        }
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(para);
            mensaje.setSubject(asunto);
            mensaje.setText(texto);
            sender.send(mensaje);
            return true;
        } catch (MailException e) {
            log.warn("No se pudo enviar el correo a {}: {}", para, e.getMessage());
            return false;
        }
    }
}

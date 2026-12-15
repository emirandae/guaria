package com.guaria.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Envía los correos de la tienda: verificación de la cuenta (HU-06),
 * recuperación de la contraseña (HU-07), aviso de favoritos que vuelven a
 * tener stock (HU-13), confirmación del pedido con su comprobante electrónico
 * en PDF y XML (HU-11) y cada cambio de estado del pedido (HU-12, HU-17).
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

    /* Archivo adjunto: nombre, tipo de contenido y bytes */
    public record Adjunto(String nombre, String tipo, byte[] contenido) {

    }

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

    /* Correo con archivos adjuntos, como la factura en PDF y XML (HU-11) */
    public boolean enviar(String para, String asunto, String texto, List<Adjunto> adjuntos) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (!habilitado || sender == null) {
            String nombres = adjuntos.stream()
                    .map(a -> a.nombre() + " (" + a.contenido().length + " bytes)")
                    .collect(Collectors.joining(", "));
            log.info("[Correo en modo demostración] Para: {} | Asunto: {} | Adjuntos: {}\n{}", para, asunto, nombres, texto);
            return false;
        }
        try {
            MimeMessage mensaje = sender.createMimeMessage();
            MimeMessageHelper ayuda = new MimeMessageHelper(mensaje, true, "UTF-8");
            ayuda.setFrom(remitente);
            ayuda.setTo(para);
            ayuda.setSubject(asunto);
            ayuda.setText(texto);
            for (Adjunto a : adjuntos) {
                ayuda.addAttachment(a.nombre(), new ByteArrayResource(a.contenido()), a.tipo());
            }
            sender.send(mensaje);
            return true;
        } catch (MessagingException | MailException e) {
            log.warn("No se pudo enviar el correo a {}: {}", para, e.getMessage());
            return false;
        }
    }
}

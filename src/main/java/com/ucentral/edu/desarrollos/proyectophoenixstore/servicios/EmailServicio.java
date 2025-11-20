package com.ucentral.edu.desarrollos.proyectophoenixstore.servicios;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.File;

@Slf4j
@Service
public class EmailServicio {

    private final JavaMailSender mailSender;

    @Autowired
    public EmailServicio(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Envía una factura PDF al correo del cliente.
     */
    public void enviarFacturaConPDF(String destinatario, String asunto, String cuerpo, File archivoPDF) {
        try {
            log.info("📧 Enviando factura a {}", destinatario);

            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");

            helper.setTo(destinatario);
            helper.setSubject(asunto);
            helper.setText(cuerpo, true); // true = HTML

            if (archivoPDF != null && archivoPDF.exists()) {
                FileSystemResource file = new FileSystemResource(archivoPDF);
                helper.addAttachment(archivoPDF.getName(), file);
                log.debug("📎 Adjuntado archivo PDF: {}", archivoPDF.getAbsolutePath());
            } else {
                log.warn("⚠️ No se adjuntó el PDF: archivo no encontrado o nulo.");
            }

            mailSender.send(mensaje);
            log.info("✅ Correo enviado exitosamente a {}", destinatario);

        } catch (MessagingException e) {
            log.error("❌ Error al enviar correo: {}", e.getMessage(), e);
        }
    }
}

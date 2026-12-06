package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.Notificacion;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.repository.NotificacionRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
@Transactional
public class NotificacionService {

    private static final Logger logger = LoggerFactory.getLogger(NotificacionService.class);

    private final NotificacionRepository notificacionRepository;
    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final String correoRemitente;

    public NotificacionService(
            NotificacionRepository notificacionRepository,
            JavaMailSender mailSender,
            TemplateEngine templateEngine,
            @Value("${spring.mail.username:}") String correoRemitente) {
        this.notificacionRepository = notificacionRepository;
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.correoRemitente = correoRemitente;
    }

    public void notificarRegistro(Usuario usuario) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", usuario.getNombre());
        publicar(usuario, null, "REGISTRO", "Bienvenido a Pejibayera del Este",
                "Tu cuenta fue registrada correctamente.",
                "correo/notificacion-registro", "Bienvenido a Pejibayera del Este", datos);
    }

    public void notificarCambioEstado(
            Pedido pedido, String estadoAnterior, String estadoNuevo, String motivo) {
        Map<String, Object> datos = datosPedido(pedido);
        datos.put("estadoAnterior", estadoAnterior == null ? "Sin estado anterior" : estadoAnterior);
        datos.put("estadoNuevo", estadoNuevo);
        datos.put("motivo", motivo == null ? "" : motivo);
        String mensaje = "El pedido #" + pedido.getIdPedido()
                + " cambió de estado: " + (estadoAnterior == null ? "Nuevo" : estadoAnterior)
                + " → " + estadoNuevo + ".";
        if (motivo != null && !motivo.isBlank()) {
            mensaje += " Motivo: " + motivo;
        }
        publicar(pedido.getUsuario(), pedido, "PEDIDO_ESTADO",
                "Actualización del pedido #" + pedido.getIdPedido(), mensaje,
                "correo/notificacion-pedido-estado",
                "Actualización del pedido #" + pedido.getIdPedido(), datos);
    }

    public void notificarPagoAprobado(Pedido pedido) {
        Map<String, Object> datos = datosPedido(pedido);
        datos.put("total", pedido.getTotal());
        publicar(pedido.getUsuario(), pedido, "PAGO_APROBADO",
                "Pago aprobado - Pedido #" + pedido.getIdPedido(),
                "Tu pago fue aprobado y el pedido quedó confirmado.",
                "correo/notificacion-pago-aprobado",
                "Pago aprobado - Pedido #" + pedido.getIdPedido(), datos);
    }

    private Map<String, Object> datosPedido(Pedido pedido) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", pedido.getUsuario().getNombre());
        datos.put("idPedido", pedido.getIdPedido());
        datos.put("empresa", pedido.getEmpresa() == null ? "Pejibayera del Este"
                : pedido.getEmpresa().getNombre());
        datos.put("total", pedido.getTotal());
        datos.put("fecha", pedido.getFecha());
        return datos;
    }

    private void publicar(Usuario usuario, Pedido pedido, String tipo,
            String titulo, String mensaje, String plantilla, String asunto,
            Map<String, Object> datos) {

        if (usuario == null) {
            return;
        }

        // La bandeja y el correo respetan preferencias independientes.
        if (!Boolean.FALSE.equals(usuario.getRecibirNotificacionesPlataforma())) {
            Notificacion notificacion = new Notificacion();
            notificacion.setUsuario(usuario);
            notificacion.setPedido(pedido);
            notificacion.setTipo(tipo);
            notificacion.setTitulo(titulo);
            notificacion.setMensaje(mensaje);
            notificacion.setLeida(false);
            notificacionRepository.save(notificacion);
        }

        if (!Boolean.FALSE.equals(usuario.getRecibirNotificacionesCorreo())) {
            enviarCorreo(usuario.getCorreo(), asunto, plantilla, datos);
        }
    }

    private void enviarCorreo(String destinatario, String asunto,
            String plantilla, Map<String, Object> datos) {
        if (correoRemitente == null || correoRemitente.isBlank()
                || destinatario == null || destinatario.isBlank()) {
            logger.info("Correo de notificación omitido: configure el remitente y el destinatario.");
            return;
        }

        try {
            Context contexto = new Context();
            contexto.setVariables(datos);
            String contenido = templateEngine.process(plantilla, contexto);

            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(correoRemitente);
            helper.setTo(destinatario);
            helper.setSubject(asunto);
            helper.setText(contenido, true);
            mailSender.send(mensaje);
        } catch (Exception ex) {
            // Un fallo SMTP no debe cancelar el registro, pago o cambio de pedido.
            logger.warn("No se pudo enviar el correo de notificación a {}: {}",
                    destinatario, ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<Notificacion> listarPorUsuario(Integer idUsuario) {
        return notificacionRepository.findByUsuario_IdUsuarioOrderByFechaCreacionDesc(idUsuario);
    }

    @Transactional(readOnly = true)
    public long contarNoLeidas(Integer idUsuario) {
        return notificacionRepository.countByUsuario_IdUsuarioAndLeidaFalse(idUsuario);
    }

    public void cambiarEstadoLectura(Integer idNotificacion, Integer idUsuario, boolean leida) {
        Notificacion notificacion = notificacionRepository
                .findByIdNotificacionAndUsuario_IdUsuario(idNotificacion, idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La notificación no existe o no pertenece a su cuenta."));
        notificacion.setLeida(leida);
        notificacionRepository.save(notificacion);
    }
}

package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.repository.PagoRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ComprobanteService {

    private final JavaMailSender mailSender;
    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final String correoRemitente;

    public ComprobanteService(JavaMailSender mailSender,
            PedidoRepository pedidoRepository, PagoRepository pagoRepository,
            @Value("${spring.mail.username:}") String correoRemitente) {
        this.mailSender = mailSender;
        this.pedidoRepository = pedidoRepository;
        this.pagoRepository = pagoRepository;
        this.correoRemitente = correoRemitente;
    }

    @Transactional
    public void enviarComprobante(Integer idPedido) {
        Pago pago = pagoRepository.buscarPorPedidoParaActualizar(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pago del pedido."));

        if (pago.getEstado() != EstadoPago.APROBADO) {
            throw new IllegalStateException(
                    "No se puede enviar el comprobante de un pago no aprobado.");
        }
        if (Boolean.TRUE.equals(pago.getComprobanteEnviado())) {
            return;
        }
        if (correoRemitente == null || correoRemitente.isBlank()) {
            throw new IllegalStateException(
                    "Configure spring.mail.username antes de enviar comprobantes.");
        }

        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el pedido."));
        if (!"Confirmado".equalsIgnoreCase(pedido.getEstado())) {
            throw new IllegalStateException(
                    "No se puede enviar el comprobante de un pedido no confirmado.");
        }

        DecimalFormat formatoMoneda = new DecimalFormat(
                "#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        String monto = "₡" + formatoMoneda.format(pedido.getTotal());
        String destinatario = pedido.getUsuario().getCorreo();

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setFrom(correoRemitente);
            helper.setTo(destinatario);
            helper.setSubject("Comprobante de compra - Pedido #" + pedido.getIdPedido());

            String contenido = "<html><body>"
                    + "<h2>Pejibayera del Este</h2>"
                    + "<h3>Comprobante de compra</h3>"
                    + "<p>¡Gracias por realizar tu compra!</p>"
                    + "<p><b>Número de pedido:</b> " + pedido.getIdPedido() + "</p>"
                    + "<p><b>Fecha:</b> " + pedido.getFecha() + "</p>"
                    + "<p><b>Empresa:</b> " + pedido.getEmpresa().getNombre() + "</p>"
                    + "<p><b>Total pagado:</b> " + monto + "</p>"
                    + "<p><b>Estado:</b> Confirmado</p><hr>"
                    + "<p>Gracias por confiar en nosotros.</p>"
                    + "</body></html>";
            helper.setText(contenido, true);
            mailSender.send(mensaje);

            // Solo se marca como enviado después de que JavaMailSender termina.
            pago.setComprobanteEnviado(true);
            pagoRepository.save(pago);
        } catch (MessagingException ex) {
            throw new IllegalStateException("No se pudo generar el comprobante.", ex);
        }
    }
}

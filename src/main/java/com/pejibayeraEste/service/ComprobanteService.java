/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.repository.PedidoRepository;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ComprobanteService {

    private final JavaMailSender mailSender;
    private final PedidoRepository pedidoRepository;
    private final String correoRemitente;

    public ComprobanteService(
            JavaMailSender mailSender,
            PedidoRepository pedidoRepository,
            @Value("${spring.mail.username}") String correoRemitente) {

        this.mailSender = mailSender;
        this.pedidoRepository = pedidoRepository;
        this.correoRemitente = correoRemitente;
    }

    @Transactional(readOnly = true)
    public void enviarComprobante(Integer idPedido) {

        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                "No se encontró el pedido."));

        if (!"Confirmado".equalsIgnoreCase(pedido.getEstado())) {
            throw new IllegalStateException(
                    "No se puede enviar el comprobante de un pedido no confirmado.");
        }

        String destinatario = pedido.getUsuario().getCorreo();

        try {

            MimeMessage mensaje = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    mensaje, true, "UTF-8");

            helper.setFrom(correoRemitente);
            helper.setTo(destinatario);

            helper.setSubject(
                    "Comprobante de compra - Pedido #"
                    + pedido.getIdPedido());

            String contenido
                    = "<html>"
                    + "<body>"
                    + "<h2>Pejibayera del Este</h2>"
                    + "<h3>Comprobante de compra</h3>"
                    + "<p>¡Gracias por realizar tu compra!</p>"
                    + "<p><b>Número de pedido:</b> "
                    + pedido.getIdPedido() + "</p>"
                    + "<p><b>Fecha:</b> "
                    + pedido.getFecha() + "</p>"
                    + "<p><b>Empresa:</b> "
                    + pedido.getEmpresa().getNombre() + "</p>"
                    + "<p><b>Total pagado:</b> $ "
                    + pedido.getTotal() + "</p>"
                    + "<p><b>Estado:</b> Confirmado</p>"
                    + "<hr>"
                    + "<p>Gracias por confiar en nosotros.</p>"
                    + "</body>"
                    + "</html>";

            helper.setText(contenido, true);

            mailSender.send(mensaje);

        } catch (MessagingException e) {

            throw new IllegalStateException(
                    "No se pudo generar el comprobante.", e);
        }
    }

}


package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.service.PagoService;
import com.pejibayeraEste.service.FacturaService;
import com.pejibayeraEste.service.ComprobanteService;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhook/stripe")
public class StripeWebController {

    private static final Logger logger =
            LoggerFactory.getLogger(StripeWebController.class);

    private final PagoService pagoService;
    private final FacturaService facturaService;
    private final ComprobanteService comprobanteService;

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    public StripeWebController(
            PagoService pagoService,
            FacturaService facturaService,
            ComprobanteService comprobanteService) {

        this.pagoService = pagoService;
        this.facturaService = facturaService;
        this.comprobanteService = comprobanteService;
    }

    @PostMapping
    public ResponseEntity<String> recibirEvento(
            @RequestBody String payload,
            @RequestHeader(
                    value = "Stripe-Signature",
                    required = false
            ) String signature) {

        // Verificar que se recibió la firma.
        if (signature == null || signature.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("No se recibió la firma de Stripe.");
        }

        Event evento;

        // Validar que el evento provenga realmente de Stripe.
        try {
            evento = Webhook.constructEvent(
                    payload,
                    signature,
                    webhookSecret
            );

        } catch (SignatureVerificationException ex) {
            logger.warn("Firma de webhook de Stripe no válida.");
            return ResponseEntity.badRequest()
                    .body("Firma de Stripe no válida.");
        }

        // Obtener el objeto de la sesión.
        StripeObject objeto = evento.getDataObjectDeserializer()
                .getObject()
                .orElse(null);

        if (!(objeto instanceof Session)) {
            logger.info(
                    "Evento de Stripe recibido sin objeto Session: {}",
                    evento.getType()
            );

            // Se ignora para evitar reintentos innecesarios.
            return ResponseEntity.ok("Evento recibido.");
        }

        Session sesion = (Session) objeto;

        try {

            switch (evento.getType()) {

                case "checkout.session.completed":

                    // Confirmar únicamente si Stripe indica que fue pagado.
                    if ("paid".equals(sesion.getPaymentStatus())) {
                        confirmarPago(sesion);
                    }

                    break;

                case "checkout.session.async_payment_succeeded":

                    if ("paid".equals(sesion.getPaymentStatus())) {
                        confirmarPago(sesion);
                    }

                    break;

                case "checkout.session.async_payment_failed":
                case "checkout.session.expired":

                    pagoService.procesarPagoRechazado(
                            sesion.getId()
                    );

                    break;

                default:

                    logger.info(
                            "Evento de Stripe ignorado: {}",
                            evento.getType()
                    );

                    break;
            }

            return ResponseEntity.ok("Evento procesado correctamente.");

        } catch (Exception ex) {

            // Stripe puede volver a enviar el evento si recibe un error.
            logger.error(
                    "Error procesando el evento de Stripe: {}",
                    evento.getType(),
                    ex
            );

            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR
            ).body("No fue posible procesar el evento.");
        }
    }

    private void confirmarPago(Session sesion) {

        Pago pagoExistente = pagoService
                .buscarPagoPorReferencia(sesion.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pago asociado a Stripe."
                ));

        boolean yaEstabaAprobado =
                pagoExistente.getEstado() == EstadoPago.APROBADO;

        Integer idPedido = pagoService.procesarPagoAprobado(
                sesion.getId()
        );

        // Generar factura. El servicio debe conservar su validación
        // para no crear facturas duplicadas.
        facturaService.generarFactura(idPedido);

        // Evitar enviar nuevamente el comprobante en reintentos normales.
        if (!yaEstabaAprobado) {
            comprobanteService.enviarComprobante(idPedido);
        }
    }
}

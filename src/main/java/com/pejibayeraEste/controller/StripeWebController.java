
package com.pejibayeraEste.controller;


import com.pejibayeraEste.service.PagoService;
import com.pejibayeraEste.service.FacturaService;
import com.pejibayeraEste.service.ComprobanteService;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhook/stripe")
public class StripeWebController {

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
            @RequestHeader("Stripe-Signature") String signature) {

        Event evento;

        // Verificar que el evento realmente provenga de Stripe
        try {
            evento = Webhook.constructEvent(
                    payload,
                    signature,
                    webhookSecret
            );

        } catch (SignatureVerificationException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Firma de Stripe no válida.");
        }

        // Obtener la sesión de Checkout
        StripeObject objeto = evento.getDataObjectDeserializer()
                .getObject()
                .orElse(null);

        if (!(objeto instanceof Session)) {
            return ResponseEntity.ok("Evento recibido.");
        }

        Session sesion = (Session) objeto;

        try {

            switch (evento.getType()) {

                case "checkout.session.completed":

                    if ("paid".equals(sesion.getPaymentStatus())) {

                        Integer idPedido =
                                pagoService.procesarPagoAprobado(
                                        sesion.getId()
                                );

                        facturaService.generarFactura(idPedido);

                        comprobanteService.enviarComprobante(idPedido);
                    }

                    break;

                case "checkout.session.async_payment_succeeded":

                    Integer idPedidoAprobado =
                            pagoService.procesarPagoAprobado(
                                    sesion.getId()
                            );

                    facturaService.generarFactura(idPedidoAprobado);

                    comprobanteService.enviarComprobante(
                            idPedidoAprobado
                    );

                    break;

                case "checkout.session.async_payment_failed":
                case "checkout.session.expired":

                    pagoService.procesarPagoRechazado(
                            sesion.getId()
                    );

                    break;

                default:
                    // Ignorar eventos que no necesitamos procesar
                    break;
            }

            return ResponseEntity.ok("Evento procesado correctamente.");

        } catch (Exception ex) {

            // Stripe puede volver a enviar el evento si recibe un error.
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("No fue posible procesar el evento.");
        }
    }
}

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.Pedido;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
@Service
public class PasarelaPagoService {
    
  private final StripeClient stripeClient;
    private final String baseUrl;

    public PasarelaPagoService(
            StripeClient stripeClient,
            @Value("${app.base-url}") String baseUrl) {

        this.stripeClient = stripeClient;
        this.baseUrl = baseUrl;
    }

    public Session crearSesionPago(Pedido pedido) {

        try {

            BigDecimal monto = pedido.getTotal();

            long montoCentimos = monto
                    .multiply(new BigDecimal("100"))
                    .longValueExact();

            SessionCreateParams params =
                    SessionCreateParams.builder()

                    .setMode(SessionCreateParams.Mode.PAYMENT)

                    .setSuccessUrl(
                        baseUrl +
                        "/pagos/resultado?session_id={CHECKOUT_SESSION_ID}"
                    )

                    .setCancelUrl(
                        baseUrl +
                        "/pagos/cancelado?idPedido=" +
                        pedido.getIdPedido()
                    )

                    .setClientReferenceId(
                        pedido.getIdPedido().toString()
                    )

                  
                    .addLineItem(
                        SessionCreateParams.LineItem.builder()

                        .setQuantity(1L)

                        .setPriceData(
                            SessionCreateParams.LineItem.PriceData.builder()

                            .setCurrency("usd")

                            .setUnitAmount(montoCentimos)

                            .setProductData(
                                SessionCreateParams.LineItem.PriceData.ProductData
                                .builder()
                                .setName(
                                    "Pedido #" + pedido.getIdPedido()
                                )
                                .build()
                            )

                            .build()
                        )

                        .build()
                    )

                    .putMetadata(
                        "idPedido",
                        pedido.getIdPedido().toString()
                    )

                    .build();

            return stripeClient.v1()
                    .checkout()
                    .sessions()
                    .create(params);

        } catch (StripeException e) {

            throw new IllegalStateException(
                    "No se pudo crear la sesión de pago en Stripe.",
                    e
            );
        }
    }    
    
    
    
    
    
    
    
}

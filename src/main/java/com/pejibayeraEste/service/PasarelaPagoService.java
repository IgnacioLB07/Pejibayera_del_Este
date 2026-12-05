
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

        if (pedido == null || pedido.getIdPedido() == null) {
            throw new IllegalArgumentException(
                    "El pedido no es válido."
            );
        }

        BigDecimal monto = pedido.getTotal();

        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El monto debe ser mayor que cero."
            );
        }

        try {

            // CRC utiliza dos decimales en Stripe.
            // Ejemplo: ₡10 000,00 se envía como 1000000.
            long montoUnidadMenor = monto
                    .multiply(new BigDecimal("100"))
                    .longValueExact();

            SessionCreateParams params =
                    SessionCreateParams.builder()

                    .setMode(SessionCreateParams.Mode.PAYMENT)

                    .setSuccessUrl(
                            baseUrl
                            + "/pagos/resultado?session_id={CHECKOUT_SESSION_ID}"
                    )

                    .setCancelUrl(
                            baseUrl
                            + "/pagos/cancelado?idPedido="
                            + pedido.getIdPedido()
                    )

                    .setClientReferenceId(
                            pedido.getIdPedido().toString()
                    )

                    .addLineItem(
                            SessionCreateParams.LineItem.builder()

                            .setQuantity(1L)

                            .setPriceData(
                                    SessionCreateParams.LineItem.PriceData.builder()

                                    .setCurrency("crc")

                                    .setUnitAmount(montoUnidadMenor)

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

        } catch (StripeException ex) {

            throw new IllegalStateException(
                    "No se pudo crear la sesión de pago en Stripe.",
                    ex
            );

        } catch (ArithmeticException ex) {

            throw new IllegalArgumentException(
                    "El monto del pedido tiene un formato inválido.",
                    ex
            );
        }
    }
}

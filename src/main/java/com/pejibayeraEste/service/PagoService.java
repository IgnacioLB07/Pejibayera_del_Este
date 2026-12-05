
package com.pejibayeraEste.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.Pedido;

import com.pejibayeraEste.repository.PagoRepository;
import com.pejibayeraEste.repository.PedidoRepository;

import com.stripe.model.checkout.Session;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PagoService {

    private final PagoRepository pagoRepository;
    private final PedidoRepository pedidoRepository;
    private final PasarelaPagoService pasarelaPagoService;
    private final CompraService compraService;

    public PagoService(
            PagoRepository pagoRepository,
            PedidoRepository pedidoRepository,
            PasarelaPagoService pasarelaPagoService,
            CompraService compraService) {

        this.pagoRepository = pagoRepository;
        this.pedidoRepository = pedidoRepository;
        this.pasarelaPagoService = pasarelaPagoService;
        this.compraService = compraService;
    }

    // Iniciar el proceso de pago
    public Session iniciarPago(
            Integer idPedido,
            Integer idUsuario,
            String metodoPago) {

        // Validar el método de pago disponible
        if (metodoPago == null
                || !metodoPago.trim().equalsIgnoreCase("Tarjeta")) {

            throw new IllegalArgumentException(
                    "El método de pago seleccionado no está disponible.");
        }

        String metodoSeleccionado = metodoPago.trim();

        // Buscar el pedido y comprobar que pertenezca al usuario
        Pedido pedido = pedidoRepository
                .findByIdPedidoAndUsuario_IdUsuario(
                        idPedido, idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El pedido no existe o no pertenece al usuario."));

        // Verificar que el pedido esté pendiente
        if (!"Pendiente".equalsIgnoreCase(pedido.getEstado())) {
            throw new IllegalStateException(
                    "El pedido no se encuentra pendiente.");
        }

        // Buscar si ya existe un pago para este pedido
        Pago pago = pagoRepository
                .findByPedido_IdPedido(idPedido)
                .orElseGet(Pago::new);

        // No permitir otro pago si ya fue aprobado
        if (pago.getEstado() == EstadoPago.APROBADO) {
            throw new IllegalStateException(
                    "Este pedido ya tiene un pago aprobado.");
        }

        // Crear sesión de Stripe
        Session sesion = pasarelaPagoService.crearSesionPago(pedido);

        // Registrar el pago
        pago.setPedido(pedido);
        pago.setMetodoPago(metodoSeleccionado);
        pago.setMonto(pedido.getTotal());
        pago.setEstado(EstadoPago.PENDIENTE);
        pago.setReferenciaTransaccion(sesion.getId());

        pagoRepository.save(pago);

        return sesion;
    }

    // Consultar el pago de un pedido
    @Transactional(readOnly = true)
    public Optional<Pago> buscarPagoPorPedido(Integer idPedido) {

        return pagoRepository.findByPedido_IdPedido(idPedido);
    }

    // Consultar un pago mediante la referencia de Stripe
    @Transactional(readOnly = true)
    public Optional<Pago> buscarPagoPorReferencia(String referencia) {

        return pagoRepository.findByReferenciaTransaccion(referencia);
    }

    // Consultar todos los pagos
    @Transactional(readOnly = true)
    public List<Pago> listarPagos() {

        return pagoRepository.findAll();
    }

    // Consultar pagos de un usuario
    @Transactional(readOnly = true)
    public List<Pago> listarPagosPorUsuario(Integer idUsuario) {

        return pagoRepository
                .findByPedido_Usuario_IdUsuarioOrderByFechaCreacionDesc(
                        idUsuario);
    }

    // Procesar pago aprobado
    public Integer procesarPagoAprobado(String sessionId) {

        Pago pago = pagoRepository
                .findByReferenciaTransaccion(sessionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pago."));

        // Evitar procesar dos veces el mismo pago
        if (pago.getEstado() == EstadoPago.APROBADO) {
            return pago.getPedido().getIdPedido();
        }

        if (pago.getEstado() != EstadoPago.PENDIENTE) {
            throw new IllegalStateException(
                    "El pago ya fue rechazado.");
        }

        Pedido pedido = pago.getPedido();

        pago.setEstado(EstadoPago.APROBADO);
        pago.setFechaPago(LocalDateTime.now());

        pedido.setEstado("Confirmado");

        pedidoRepository.save(pedido);
        pagoRepository.save(pago);

        return pedido.getIdPedido();
    }

    // Procesar pago rechazado
    public void procesarPagoRechazado(String sessionId) {

        Pago pago = pagoRepository
                .findByReferenciaTransaccion(sessionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pago."));

        // Evitar devolver existencias dos veces
        if (pago.getEstado() != EstadoPago.PENDIENTE) {
            return;
        }

        Pedido pedido = pago.getPedido();

        compraService.cancelarPedidoDeUsuario(
                pedido.getIdPedido(),
                pedido.getUsuario().getIdUsuario());

        pago.setEstado(EstadoPago.RECHAZADO);

        pagoRepository.save(pago);
    }
}

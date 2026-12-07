package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.repository.PagoRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import com.stripe.model.checkout.Session;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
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

    public Session iniciarPago(Integer idPedido, Integer idUsuario, String metodoPago) {
        if (metodoPago == null || !metodoPago.trim().equalsIgnoreCase("Tarjeta")) {
            throw new IllegalArgumentException(
                    "El método de pago seleccionado no está disponible.");
        }

        Pedido pedido = pedidoRepository
                .findByIdPedidoAndUsuario_IdUsuario(idPedido, idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El pedido no existe o no pertenece al usuario."));

        if (!"Pendiente".equalsIgnoreCase(pedido.getEstado())) {
            throw new IllegalStateException("El pedido no se encuentra pendiente.");
        }

        Pago pago = pagoRepository.findByPedido_IdPedido(idPedido)
                .orElseGet(Pago::new);

        if (pago.getEstado() == EstadoPago.APROBADO) {
            throw new IllegalStateException("Este pedido ya tiene un pago aprobado.");
        }
        if (pago.getEstado() == EstadoPago.PENDIENTE
                && pago.getReferenciaTransaccion() != null) {
            throw new IllegalStateException(
                    "El pedido ya tiene una sesión de pago pendiente. Espere su resultado o cancele esa sesión.");
        }

        Session sesion = pasarelaPagoService.crearSesionPago(pedido);
        pago.setPedido(pedido);
        pago.setMetodoPago(metodoPago.trim());
        pago.setMonto(pedido.getTotal());
        pago.setEstado(EstadoPago.PENDIENTE);
        pago.setReferenciaTransaccion(sesion.getId());
        pago.setComprobanteEnviado(false);
        pagoRepository.save(pago);
        return sesion;
    }

    @Transactional(readOnly = true)
    public Optional<Pago> buscarPagoPorPedido(Integer idPedido) {
        return pagoRepository.findByPedido_IdPedido(idPedido);
    }

    @Transactional(readOnly = true)
    public Optional<Pago> buscarPagoPorReferencia(String referencia) {
        return pagoRepository.findByReferenciaTransaccion(referencia);
    }

    @Transactional(readOnly = true)
    public List<Pago> listarPagos() {
        return pagoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Pago> listarPagosPorUsuario(Integer idUsuario) {
        return pagoRepository
                .findByPedido_Usuario_IdUsuarioOrderByFechaCreacionDesc(idUsuario);
    }

    public Integer procesarPagoAprobado(String sessionId) {
        Pago pago = pagoRepository.buscarPorReferenciaParaActualizar(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el pago."));

        if (pago.getEstado() == EstadoPago.APROBADO) {
            return pago.getPedido().getIdPedido();
        }
        if (pago.getEstado() == EstadoPago.RECHAZADO) {
            throw new IllegalStateException(
                    "La sesión ya fue cancelada. No se puede confirmar este pedido.");
        }

        Pedido pedido = pago.getPedido();
        if (!"Pendiente".equalsIgnoreCase(pedido.getEstado())) {
            throw new IllegalStateException(
                    "El pedido ya no está pendiente y no puede confirmarse desde este pago.");
        }

        pago.setEstado(EstadoPago.APROBADO);
        pago.setFechaPago(LocalDateTime.now());
        compraService.confirmarPedidoPorPago(pedido.getIdPedido());
        pagoRepository.save(pago);
        return pedido.getIdPedido();
    }

    public void procesarPagoRechazado(String sessionId) {
        Pago pago = pagoRepository.buscarPorReferenciaParaActualizar(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el pago."));

        if (pago.getEstado() != EstadoPago.PENDIENTE) {
            return;
        }

        Pedido pedido = pago.getPedido();
        if ("Pendiente".equalsIgnoreCase(pedido.getEstado())) {
            compraService.cancelarPedidoDeUsuario(
                    pedido.getIdPedido(), pedido.getUsuario().getIdUsuario());
        } else if (!"Cancelado".equalsIgnoreCase(pedido.getEstado())) {
            throw new IllegalStateException(
                    "El pedido tiene un estado que no permite rechazar el pago automáticamente.");
        }

        pago.setEstado(EstadoPago.RECHAZADO);
        pagoRepository.save(pago);
    }

    /**
     * Cancela un pedido pendiente del propio cliente. Si existe una sesión
     * abierta, primero se expira en Stripe; solo después se devuelve el stock.
     * La operación es idempotente para no devolver existencias dos veces.
     */
    public EstadoPago cancelarPedidoPorUsuario(Integer idPedido, Integer idUsuario) {
        return cancelarPedidoPorUsuario(idPedido, idUsuario,
                "Cancelación solicitada por el cliente.", "No disponible");
    }

    public EstadoPago cancelarPedidoPorUsuario(
            Integer idPedido, Integer idUsuario, String motivo, String ip) {
        Pedido pedido = pedidoRepository
                .findByIdPedidoAndUsuario_IdUsuario(idPedido, idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El pedido no existe o no pertenece a su cuenta."));

        Pago pago = pagoRepository.buscarPorPedidoParaActualizar(idPedido).orElse(null);

        if (pago != null && pago.getEstado() == EstadoPago.APROBADO) {
            return EstadoPago.APROBADO;
        }
        if (pago != null && pago.getEstado() == EstadoPago.RECHAZADO) {
            if ("Pendiente".equalsIgnoreCase(pedido.getEstado())) {
                compraService.cancelarPedidoDeUsuario(idPedido, idUsuario, motivo, ip);
            } else if (!"Cancelado".equalsIgnoreCase(pedido.getEstado())) {
                throw new IllegalStateException(
                        "Este pedido ya no se encuentra en un estado que permita cancelarlo.");
            }
            return EstadoPago.RECHAZADO;
        }

        if (pago != null && pago.getReferenciaTransaccion() != null) {
            boolean sesionExpirada = pasarelaPagoService.expirarSesionCheckout(
                    pago.getReferenciaTransaccion());
            if (!sesionExpirada) {
                return EstadoPago.PENDIENTE;
            }
        }

        if ("Pendiente".equalsIgnoreCase(pedido.getEstado())) {
            compraService.cancelarPedidoDeUsuario(idPedido, idUsuario, motivo, ip);
        } else if (!"Cancelado".equalsIgnoreCase(pedido.getEstado())) {
            throw new IllegalStateException(
                    "Este pedido ya no se encuentra en un estado que permita cancelarlo.");
        }

        if (pago != null) {
            pago.setEstado(EstadoPago.RECHAZADO);
            pagoRepository.save(pago);
            return EstadoPago.RECHAZADO;
        }

        return null;
    }
}

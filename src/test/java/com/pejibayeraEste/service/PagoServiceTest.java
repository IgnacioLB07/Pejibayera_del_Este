package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.repository.PagoRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagoServiceTest {

    @Mock
    private PagoRepository pagoRepository;
    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private PasarelaPagoService pasarelaPagoService;
    @Mock
    private CompraService compraService;

    private PagoService pagoService;

    @BeforeEach
    void prepararServicio() {
        pagoService = new PagoService(
                pagoRepository, pedidoRepository, pasarelaPagoService, compraService);
    }

    @Test
    void rechazaUnMetodoDePagoNoConfigurado() {
        assertThrows(IllegalArgumentException.class,
                () -> pagoService.iniciarPago(1, 1, "Efectivo"));
    }

    @Test
    void confirmaUnPagoPendienteYActualizaElPedido() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(7);
        Pedido pedido = new Pedido();
        pedido.setIdPedido(25);
        pedido.setUsuario(cliente);
        pedido.setEstado("Pendiente");

        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setEstado(EstadoPago.PENDIENTE);

        when(pagoRepository.buscarPorReferenciaParaActualizar("cs_test_25"))
                .thenReturn(Optional.of(pago));

        Integer resultado = pagoService.procesarPagoAprobado("cs_test_25");

        assertEquals(25, resultado);
        assertEquals(EstadoPago.APROBADO, pago.getEstado());
        verify(compraService).confirmarPedidoPorPago(25);
        verify(pagoRepository).save(pago);
    }

    @Test
    void rechazoDevuelveElPedidoAlServicioDeInventarioUnaSolaVez() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(7);
        Pedido pedido = new Pedido();
        pedido.setIdPedido(26);
        pedido.setUsuario(cliente);
        pedido.setEstado("Pendiente");

        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setEstado(EstadoPago.PENDIENTE);

        when(pagoRepository.buscarPorReferenciaParaActualizar("cs_test_26"))
                .thenReturn(Optional.of(pago));

        pagoService.procesarPagoRechazado("cs_test_26");

        assertEquals(EstadoPago.RECHAZADO, pago.getEstado());
        verify(compraService).cancelarPedidoDeUsuario(26, 7);
    }

    @Test
    void noCancelaUnPagoQueYaFueAprobado() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(7);
        Pedido pedido = new Pedido();
        pedido.setIdPedido(27);
        pedido.setUsuario(cliente);
        pedido.setEstado("Confirmado");

        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setEstado(EstadoPago.APROBADO);

        when(pedidoRepository.findByIdPedidoAndUsuario_IdUsuario(27, 7))
                .thenReturn(Optional.of(pedido));
        when(pagoRepository.buscarPorPedidoParaActualizar(27))
                .thenReturn(Optional.of(pago));

        EstadoPago resultado = pagoService.cancelarPedidoPorUsuario(27, 7);

        assertEquals(EstadoPago.APROBADO, resultado);
        verify(compraService, never()).cancelarPedidoDeUsuario(27, 7);
    }

    @Test
    void cancelaPedidoSinPagoRegistradoYDevuelveControlAlServicioDeCompra() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(7);
        Pedido pedido = new Pedido();
        pedido.setIdPedido(28);
        pedido.setUsuario(cliente);
        pedido.setEstado("Pendiente");

        when(pedidoRepository.findByIdPedidoAndUsuario_IdUsuario(28, 7))
                .thenReturn(Optional.of(pedido));
        when(pagoRepository.buscarPorPedidoParaActualizar(28))
                .thenReturn(Optional.empty());

        EstadoPago resultado = pagoService.cancelarPedidoPorUsuario(28, 7);

        assertNull(resultado);
        verify(compraService).cancelarPedidoDeUsuario(
                28, 7, "Cancelación solicitada por el cliente.", "No disponible");
    }
    @Test
    void cancelaPedidoSoloDespuesDeExpirarLaSesionAbiertaDeStripe() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(7);
        Pedido pedido = new Pedido();
        pedido.setIdPedido(29);
        pedido.setUsuario(cliente);
        pedido.setEstado("Pendiente");

        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setEstado(EstadoPago.PENDIENTE);
        pago.setReferenciaTransaccion("cs_test_29");

        when(pedidoRepository.findByIdPedidoAndUsuario_IdUsuario(29, 7))
                .thenReturn(Optional.of(pedido));
        when(pagoRepository.buscarPorPedidoParaActualizar(29))
                .thenReturn(Optional.of(pago));
        when(pasarelaPagoService.expirarSesionCheckout("cs_test_29"))
                .thenReturn(true);

        EstadoPago resultado = pagoService.cancelarPedidoPorUsuario(29, 7);

        assertEquals(EstadoPago.RECHAZADO, resultado);
        assertEquals(EstadoPago.RECHAZADO, pago.getEstado());
        verify(compraService).cancelarPedidoDeUsuario(
                29, 7, "Cancelación solicitada por el cliente.", "No disponible");
        verify(pagoRepository).save(pago);
    }

    @Test
    void noLiberaInventarioSiStripeYaCompletoLaSesion() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(7);
        Pedido pedido = new Pedido();
        pedido.setIdPedido(30);
        pedido.setUsuario(cliente);
        pedido.setEstado("Pendiente");

        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setEstado(EstadoPago.PENDIENTE);
        pago.setReferenciaTransaccion("cs_test_30");

        when(pedidoRepository.findByIdPedidoAndUsuario_IdUsuario(30, 7))
                .thenReturn(Optional.of(pedido));
        when(pagoRepository.buscarPorPedidoParaActualizar(30))
                .thenReturn(Optional.of(pago));
        when(pasarelaPagoService.expirarSesionCheckout("cs_test_30"))
                .thenReturn(false);

        EstadoPago resultado = pagoService.cancelarPedidoPorUsuario(30, 7);

        assertEquals(EstadoPago.PENDIENTE, resultado);
        assertEquals(EstadoPago.PENDIENTE, pago.getEstado());
        verify(compraService, never()).cancelarPedidoDeUsuario(30, 7,
                "Cancelación solicitada por el cliente.", "No disponible");
        verify(pagoRepository, never()).save(pago);
    }

    @Test
    void unPagoRechazadoNoDevuelveInventarioPorSegundaVez() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(7);
        Pedido pedido = new Pedido();
        pedido.setIdPedido(31);
        pedido.setUsuario(cliente);
        pedido.setEstado("Cancelado");

        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setEstado(EstadoPago.RECHAZADO);

        when(pagoRepository.buscarPorReferenciaParaActualizar("cs_test_31"))
                .thenReturn(Optional.of(pago));

        pagoService.procesarPagoRechazado("cs_test_31");

        verify(compraService, never()).cancelarPedidoDeUsuario(31, 7);
    }

}

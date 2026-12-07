package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Factura;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.repository.DetallePedidoRepository;
import com.pejibayeraEste.repository.FacturaRepository;
import com.pejibayeraEste.repository.PagoRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturaServiceTest {

    @Mock
    private FacturaRepository facturaRepository;
    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private PagoRepository pagoRepository;
    @Mock
    private DetallePedidoRepository detallePedidoRepository;

    private FacturaService service;

    @BeforeEach
    void prepararServicio() {
        service = new FacturaService(
                facturaRepository, pedidoRepository, pagoRepository, detallePedidoRepository);
    }

    @Test
    void extraeIvaIncluidoSinAlterarElTotal() {
        BigDecimal total = new BigDecimal("1130.00");
        assertEquals(new BigDecimal("1000.00"), service.calcularSubtotalSinIva(total));
        assertEquals(new BigDecimal("130.00"), service.calcularIvaIncluido(total));
    }

    @Test
    void noGeneraFacturaSiElPagoNoEstaAprobado() {
        Pedido pedido = new Pedido();
        pedido.setIdPedido(40);
        Pago pago = new Pago();
        pago.setEstado(EstadoPago.PENDIENTE);

        when(pedidoRepository.buscarPedidoParaActualizar(40)).thenReturn(Optional.of(pedido));
        when(facturaRepository.existsByPedido_IdPedido(40)).thenReturn(false);
        when(pagoRepository.findByPedido_IdPedido(40)).thenReturn(Optional.of(pago));

        assertThrows(IllegalStateException.class, () -> service.generarFactura(40));
    }

    @Test
    void generaFacturaSoloConPagoAprobado() {
        Pedido pedido = new Pedido();
        pedido.setIdPedido(41);
        pedido.setTotal(new BigDecimal("1500.00"));
        Pago pago = new Pago();
        pago.setEstado(EstadoPago.APROBADO);

        when(pedidoRepository.buscarPedidoParaActualizar(41)).thenReturn(Optional.of(pedido));
        when(facturaRepository.existsByPedido_IdPedido(41)).thenReturn(false);
        when(pagoRepository.findByPedido_IdPedido(41)).thenReturn(Optional.of(pago));
        when(facturaRepository.save(any(Factura.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Factura factura = service.generarFactura(41);

        assertEquals("FAC-41", factura.getNumeroFactura());
        assertEquals(new BigDecimal("1500.00"), factura.getTotal());
        assertEquals(pedido, factura.getPedido());
    }
}

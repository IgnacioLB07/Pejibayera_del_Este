package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.repository.EmpresaRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import com.pejibayeraEste.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SuperAdminServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private EmpresaRepository empresaRepository;
    @Mock
    private PedidoRepository pedidoRepository;

    private SuperAdminService service;

    @BeforeEach
    void prepararServicio() {
        service = new SuperAdminService(usuarioRepository, empresaRepository, pedidoRepository);
    }

    @Test
    void sumaLasVentasUsandoLaConsultaQueExcluyePendientesYCancelados() {
        when(pedidoRepository.sumTotal()).thenReturn(new BigDecimal("15000.00"));

        assertEquals(new BigDecimal("15000.00"), service.sumarVentas());
        verify(pedidoRepository).sumTotal();
    }

    @Test
    void listaPedidosDeEmpresasDesdeLaEmpresaAsociadaAlPedido() {
        List<Pedido> pedidos = List.of(new Pedido(), new Pedido());
        when(pedidoRepository.findAllByOrderByFechaDesc()).thenReturn(pedidos);

        assertEquals(pedidos, service.listarPedidosEmpresas());
        verify(pedidoRepository).findAllByOrderByFechaDesc();
    }
}

package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.DetallePedido;
import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Producto;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.repository.CarritoRepository;
import com.pejibayeraEste.repository.DetalleCarritoRepository;
import com.pejibayeraEste.repository.DetallePedidoRepository;
import com.pejibayeraEste.repository.HistorialEstadoPedidoRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import com.pejibayeraEste.repository.ProductoRepository;
import com.pejibayeraEste.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompraServiceTest {

    @Mock private CarritoRepository carritoRepository;
    @Mock private DetalleCarritoRepository detalleCarritoRepository;
    @Mock private PedidoRepository pedidoRepository;
    @Mock private DetallePedidoRepository detallePedidoRepository;
    @Mock private ProductoRepository productoRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private HistorialEstadoPedidoRepository historialRepository;
    @Mock private NotificacionService notificacionService;
    @Mock private AuditoriaService auditoriaService;

    private CompraService service;

    @BeforeEach
    void prepararServicio() {
        service = new CompraService(carritoRepository, detalleCarritoRepository,
                pedidoRepository, detallePedidoRepository, productoRepository,
                usuarioRepository, historialRepository, notificacionService, auditoriaService);
    }

    @Test
    void cancelaPedidoPendienteDevuelveInventarioYRegistraMotivo() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(7);
        cliente.setCorreo("cliente@example.com");
        Empresa empresa = new Empresa();
        empresa.setIdEmpresa(3);

        Pedido pedido = new Pedido();
        pedido.setIdPedido(20);
        pedido.setUsuario(cliente);
        pedido.setEmpresa(empresa);
        pedido.setEstado("Pendiente");

        Producto producto = new Producto();
        producto.setIdProducto(9);
        producto.setExistencias(4);
        DetallePedido detalle = new DetallePedido();
        detalle.setProducto(producto);
        detalle.setCantidad(2);

        when(pedidoRepository.buscarPedidoParaActualizar(20)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);
        when(detallePedidoRepository.findByPedido_IdPedido(20)).thenReturn(List.of(detalle));
        when(productoRepository.buscarParaActualizar(9)).thenReturn(Optional.of(producto));

        service.cancelarPedidoDeUsuario(20, 7, "Ya no necesito el pedido.", "127.0.0.1");

        assertEquals(6, producto.getExistencias());
        assertEquals("Cancelado", pedido.getEstado());
        verify(productoRepository).save(producto);
        verify(pedidoRepository).save(pedido);
        verify(historialRepository).save(any());
        verify(notificacionService).notificarCambioEstado(
                pedido, "Pendiente", "Cancelado", "Ya no necesito el pedido.");
        verify(auditoriaService).registrar("cliente@example.com", "Cancelación de pedido",
                "Pedido #20. Motivo: Ya no necesito el pedido.", "127.0.0.1", 3);
    }

    @Test
    void rechazaCancelacionDePedidoQueYaNoEstaPendiente() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(7);
        Pedido pedido = new Pedido();
        pedido.setIdPedido(21);
        pedido.setUsuario(cliente);
        pedido.setEstado("Confirmado");
        when(pedidoRepository.buscarPedidoParaActualizar(21)).thenReturn(Optional.of(pedido));

        assertThrows(IllegalStateException.class,
                () -> service.cancelarPedidoDeUsuario(21, 7, "Cambio de opinión."));
        verify(detallePedidoRepository, never()).findByPedido_IdPedido(21);
        verify(productoRepository, never()).save(any());
    }
}

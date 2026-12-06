package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.domain.Factura;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Rol;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.service.FacturaService;
import com.pejibayeraEste.service.UsuarioService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturaControllerTest {

    @Mock
    private FacturaService facturaService;
    @Mock
    private UsuarioService usuarioService;
    @Mock
    private Authentication authentication;

    private FacturaController controller;

    @BeforeEach
    void prepararControlador() {
        controller = new FacturaController(facturaService, usuarioService);
        when(authentication.getName()).thenReturn("admin@empresa.com");
    }

    @Test
    void administradorSoloListaFacturasDeSuEmpresa() {
        Usuario administrador = usuario(1, "Administrador", empresa(10, true));
        when(authentication.isAuthenticated()).thenReturn(true);
        when(usuarioService.buscarPorCorreo("admin@empresa.com"))
                .thenReturn(Optional.of(administrador));
        when(facturaService.listarFacturasPorEmpresa(10)).thenReturn(List.of());
        Model model = new ExtendedModelMap();

        String vista = controller.listarFacturasAdmin(authentication, model);

        assertEquals("facturas/listado-admin", vista);
        verify(facturaService).listarFacturasPorEmpresa(10);
        verify(facturaService, never()).listarFacturas();
    }

    @Test
    void administradorNoPuedeDescargarFacturaDeOtraEmpresa() {
        Usuario administrador = usuario(1, "Administrador", empresa(10, true));
        when(usuarioService.buscarPorCorreo("admin@empresa.com"))
                .thenReturn(Optional.of(administrador));

        Factura factura = new Factura();
        Pedido pedido = new Pedido();
        pedido.setEmpresa(empresa(20, true));
        factura.setPedido(pedido);
        when(facturaService.buscarPorPedido(55)).thenReturn(factura);

        var respuesta = controller.descargarFactura(55, authentication);

        assertEquals(HttpStatus.FORBIDDEN, respuesta.getStatusCode());
        verify(facturaService, never()).generarPdf(55);
    }

    @Test
    void clienteNoPuedeConsultarElListadoAdministrativo() {
        Usuario cliente = usuario(3, "Cliente", null);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(usuarioService.buscarPorCorreo("admin@empresa.com"))
                .thenReturn(Optional.of(cliente));

        assertThrows(AccessDeniedException.class,
                () -> controller.listarFacturasAdmin(authentication, new ExtendedModelMap()));
        verify(facturaService, never()).listarFacturas();
    }

    @Test
    void superadministradorPuedeListarTodasLasFacturas() {
        Usuario superadministrador = usuario(2, "Superadministrador", null);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(usuarioService.buscarPorCorreo("admin@empresa.com"))
                .thenReturn(Optional.of(superadministrador));
        when(facturaService.listarFacturas()).thenReturn(List.of());

        String vista = controller.listarFacturasAdmin(authentication, new ExtendedModelMap());

        assertEquals("facturas/listado-admin", vista);
        verify(facturaService).listarFacturas();
    }

    private Usuario usuario(Integer id, String nombreRol, Empresa empresa) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(id);
        usuario.setEmpresa(empresa);
        Rol rol = new Rol();
        rol.setNombre(nombreRol);
        usuario.setRol(rol);
        return usuario;
    }

    private Empresa empresa(Integer id, boolean activa) {
        Empresa empresa = new Empresa();
        empresa.setIdEmpresa(id);
        empresa.setActivo(activa);
        return empresa;
    }
}

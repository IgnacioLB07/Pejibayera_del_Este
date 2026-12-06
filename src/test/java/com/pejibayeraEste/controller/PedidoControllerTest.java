
package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.domain.Rol;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.service.AuditoriaService;
import com.pejibayeraEste.service.CompraService;
import com.pejibayeraEste.service.PagoService;
import com.pejibayeraEste.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoControllerTest {

    @Mock
    private CompraService compraService;

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private PagoService pagoService;

    @Mock
    private AuditoriaService auditoriaService;

    @Mock
    private Authentication authentication;

    @Mock
    private HttpServletRequest request;

    private PedidoController controller;

    @BeforeEach
    void prepararControlador() {
        controller = new PedidoController(
                compraService,
                usuarioService,
                pagoService,
                auditoriaService
        );

        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("admin@empresa.com");
    }

    @Test
    void administradorNoPuedeCambiarPedidoDeOtraEmpresa() {
        Empresa empresa = new Empresa();
        empresa.setIdEmpresa(10);
        empresa.setActivo(true);

        Rol rol = new Rol();
        rol.setNombre("Administrador");

        Usuario administrador = new Usuario();
        administrador.setIdUsuario(5);
        administrador.setEmpresa(empresa);
        administrador.setRol(rol);

        when(usuarioService.buscarPorCorreo("admin@empresa.com"))
                .thenReturn(Optional.of(administrador));

        when(compraService.buscarPedidoDeEmpresa(99, 10))
                .thenReturn(Optional.empty());

        String vista = controller.actualizarEstado(
                99,
                "Enviado",
                authentication,
                request,
                new RedirectAttributesModelMap()
        );

        assertEquals("redirect:/pedido/gestion/listado", vista);

        verify(compraService, never())
                .actualizarEstadoPedido(99, "Enviado");

        verifyNoInteractions(auditoriaService);
    }
}

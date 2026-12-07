package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.service.AuditoriaService;
import com.pejibayeraEste.service.CompraService;
import com.pejibayeraEste.service.PagoService;
import com.pejibayeraEste.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/pedido")
public class PedidoController {

    private final CompraService compraService;
    private final UsuarioService usuarioService;
    private final PagoService pagoService;
    private final AuditoriaService auditoriaService;

    public PedidoController(CompraService compraService, UsuarioService usuarioService,
            PagoService pagoService, AuditoriaService auditoriaService) {
        this.compraService = compraService;
        this.usuarioService = usuarioService;
        this.pagoService = pagoService;
        this.auditoriaService = auditoriaService;
    }

    @PostMapping("/confirmar")
    public String confirmar(Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = obtenerUsuarioActual(authentication);
            exigirCliente(usuario);
            List<Pedido> pedidos = compraService.confirmarCompra(usuario.getIdUsuario());
            redirectAttributes.addFlashAttribute("todoOk",
                    pedidos.size() == 1 ? "El pedido se registró correctamente."
                            : "Se registraron " + pedidos.size() + " pedidos, uno por cada empresa.");
            return "redirect:/pedido/historial";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            redirectAttributes.addFlashAttribute("abrirCarrito", true);
            return "redirect:/";
        }
    }

    @GetMapping("/historial")
    public String historial(Authentication authentication, Model model) {
        Usuario usuario = obtenerUsuarioActual(authentication);
        exigirCliente(usuario);
        model.addAttribute("pedidos", compraService.listarPedidosPorUsuario(usuario.getIdUsuario()));
        return "pedido/historial";
    }

    @GetMapping("/detalle")
    public String detalle(@RequestParam Integer idPedido,
            Authentication authentication, Model model) {
        Usuario usuario = obtenerUsuarioActual(authentication);
        exigirCliente(usuario);
        Pedido pedido = compraService.buscarPedidoDeUsuario(idPedido, usuario.getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El pedido no existe o no pertenece a su cuenta."));
        model.addAttribute("pedido", pedido);
        model.addAttribute("detalles", compraService.listarDetallesPedido(idPedido));
        model.addAttribute("historialEstados", compraService.listarHistorialEstados(idPedido));
        return "pedido/detalle";
    }

    @GetMapping("/gestion/listado")
    public String gestion(Authentication authentication, Model model) {
        Usuario usuario = obtenerUsuarioActual(authentication);
        String nombreRol = nombreRol(usuario);
        List<Pedido> pedidos;
        if ("Superadministrador".equalsIgnoreCase(nombreRol)) {
            pedidos = compraService.listarPedidos();
        } else if ("Administrador".equalsIgnoreCase(nombreRol)) {
            Empresa empresa = obtenerEmpresaActiva(usuario);
            pedidos = compraService.listarPedidosPorEmpresa(empresa.getIdEmpresa());
        } else {
            throw new AccessDeniedException("No tiene permisos para gestionar pedidos.");
        }
        model.addAttribute("pedidos", pedidos);
        return "pedido/gestion/listado";
    }

    @PostMapping("/gestion/estado")
    public String actualizarEstado(@RequestParam Integer idPedido,
            @RequestParam String nuevoEstado, Authentication authentication,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = obtenerUsuarioActual(authentication);
            Pedido pedido = comprobarPropiedadPedido(usuario, idPedido);
            String estadoAnterior = pedido.getEstado();
            compraService.actualizarEstadoPedido(idPedido, nuevoEstado);
            auditoriaService.registrar(authentication.getName(), "Cambiar estado de pedido",
                    "Pedido #" + idPedido + ": " + estadoAnterior + " -> " + nuevoEstado,
                    request.getRemoteAddr(), pedido.getEmpresa().getIdEmpresa());
            redirectAttributes.addFlashAttribute("todoOk", "El estado del pedido se actualizó correctamente.");
        } catch (IllegalArgumentException | IllegalStateException | AccessDeniedException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/pedido/gestion/listado";
    }

    @PostMapping("/cancelar")
    public String cancelar(@RequestParam Integer idPedido,
            @RequestParam String motivo,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = obtenerUsuarioActual(authentication);
            exigirCliente(usuario);
            var estado = pagoService.cancelarPedidoPorUsuario(
                    idPedido, usuario.getIdUsuario(), motivo, request.getRemoteAddr());
            if (estado != null && estado.name().equals("APROBADO")) {
                redirectAttributes.addFlashAttribute("error",
                        "El pago ya fue aprobado; el pedido no puede cancelarse desde esta opción.");
            } else if (estado != null && estado.name().equals("PENDIENTE")) {
                redirectAttributes.addFlashAttribute("error",
                        "Stripe ya procesó el pago. El pedido sigue pendiente de confirmación.");
            } else {
                redirectAttributes.addFlashAttribute("todoOk",
                        "El pedido fue cancelado y las existencias fueron devueltas al inventario.");
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/pedido/historial";
    }

    private Usuario obtenerUsuarioActual(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException("Debe iniciar sesión.");
        }
        return usuarioService.buscarPorCorreo(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "No se encontró el usuario de la sesión actual."));
    }

    private void exigirCliente(Usuario usuario) {
        if (usuario.getRol() == null || !"Cliente".equalsIgnoreCase(usuario.getRol().getNombre())) {
            throw new AccessDeniedException("Esta operación está disponible para clientes.");
        }
    }

    private String nombreRol(Usuario usuario) {
        return usuario.getRol() == null ? "" : usuario.getRol().getNombre();
    }

    private Empresa obtenerEmpresaActiva(Usuario usuario) {
        Empresa empresa = usuario.getEmpresa();
        if (empresa == null || !Boolean.TRUE.equals(empresa.getActivo())) {
            throw new AccessDeniedException("La empresa asignada al administrador está inactiva o no existe.");
        }
        return empresa;
    }

    private Pedido comprobarPropiedadPedido(Usuario usuario, Integer idPedido) {
        String nombreRol = nombreRol(usuario);
        if ("Superadministrador".equalsIgnoreCase(nombreRol)) {
            return compraService.buscarPedido(idPedido)
                    .orElseThrow(() -> new IllegalArgumentException("El pedido no existe."));
        }
        if ("Administrador".equalsIgnoreCase(nombreRol)) {
            Empresa empresa = obtenerEmpresaActiva(usuario);
            return compraService.buscarPedidoDeEmpresa(idPedido, empresa.getIdEmpresa())
                    .orElseThrow(() -> new AccessDeniedException(
                            "No puede modificar pedidos de otra empresa."));
        }
        throw new AccessDeniedException("No tiene permisos para gestionar pedidos.");
    }
}

package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.service.PagoService;
import com.pejibayeraEste.service.UsuarioService;
import com.pejibayeraEste.repository.PedidoRepository;

import com.stripe.model.checkout.Session;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/pagos")
public class PagoController {

    private final PagoService pagoService;
    private final UsuarioService usuarioService;
    private final PedidoRepository pedidoRepository;

    public PagoController(PagoService pagoService,
            UsuarioService usuarioService,
            PedidoRepository pedidoRepository) {
        this.pagoService = pagoService;
        this.usuarioService = usuarioService;
        this.pedidoRepository = pedidoRepository;
    }

    // Mostrar los pedidos pendientes de pago
    @GetMapping("/checkout")
    public String mostrarCheckout(
            @ModelAttribute("idsPedidos") List<Integer> idsPedidos,
            Authentication authentication,
            Model model) {

        if (authentication == null) {
            return "redirect:/login";
        }

        Usuario usuario = usuarioService.buscarPorCorreo(
                authentication.getName()
        ).orElse(null);

        if (usuario == null || idsPedidos == null || idsPedidos.isEmpty()) {
            return "redirect:/carrito/listado";
        }

        List<Pedido> pedidos = pedidoRepository.findAllById(idsPedidos)
                .stream()
                .filter(p -> Objects.equals(
                p.getUsuario().getIdUsuario(),
                usuario.getIdUsuario()))
                .filter(p -> "Pendiente".equalsIgnoreCase(p.getEstado()))
                .toList();

        if (pedidos.isEmpty()) {
            return "redirect:/carrito/listado";
        }

        model.addAttribute("pedidos", pedidos);

        return "pagos/checkout";
    }

    // Iniciar el pago de un pedido
    @PostMapping("/iniciar")
    public String iniciarPago(
            @RequestParam Integer idPedido,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (authentication == null) {
            return "redirect:/login";
        }

        try {
            Usuario usuario = usuarioService.buscarPorCorreo(
                    authentication.getName()
            ).orElse(null);

            if (usuario == null) {
                return "redirect:/login";
            }

            Session sesion = pagoService.iniciarPago(
                    idPedido,
                    usuario.getIdUsuario());

            return "redirect:" + sesion.getUrl();

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error", ex.getMessage());

            return "redirect:/carrito/listado";
        } catch (Exception ex) {

            redirectAttributes.addFlashAttribute(
                    "error", "No fue posible iniciar el pago. Inténtalo nuevamente.");

            return "redirect:/carrito/listado";
        }
    }

    // Resultado al regresar de Stripe
    @GetMapping("/resultado")
    public String resultado(
            @RequestParam(name = "session_id", required = false) String sessionId,
            Authentication authentication,
            Model model) {

        if (authentication == null) {
            return "redirect:/login";
        }

        if (sessionId == null || sessionId.isBlank()) {
            model.addAttribute("mensaje",
                    "No se recibió una referencia de pago válida.");
            return "pagos/resultado";
        }

        model.addAttribute("sessionId", sessionId);
        model.addAttribute("mensaje",
                "Estamos verificando la confirmación de tu pago.");

        return "pagos/resultado";
    }

    // Regresar cuando el usuario cancela el proceso en Stripe
    @GetMapping("/cancelado")
    public String cancelado(
            @RequestParam(required = false) Integer idPedido,
            Authentication authentication,
            Model model) {

        if (authentication == null) {
            return "redirect:/login";
        }

        model.addAttribute("idPedido", idPedido);
        model.addAttribute("mensaje",
                "El proceso de pago fue cancelado. Tu pedido todavía debe verificarse.");

        return "pagos/cancelado";
    }
}

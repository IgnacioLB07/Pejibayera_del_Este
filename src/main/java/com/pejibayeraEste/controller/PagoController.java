
package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.DetallePedido;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.dto.PagoRequest;
import com.pejibayeraEste.repository.PedidoRepository;
import com.pejibayeraEste.service.CompraService;
import com.pejibayeraEste.service.PagoService;
import com.pejibayeraEste.service.UsuarioService;

import com.stripe.model.checkout.Session;

import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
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
    private final CompraService compraService;

    public PagoController(
            PagoService pagoService,
            UsuarioService usuarioService,
            PedidoRepository pedidoRepository,
            CompraService compraService) {

        this.pagoService = pagoService;
        this.usuarioService = usuarioService;
        this.pedidoRepository = pedidoRepository;
        this.compraService = compraService;
    }

    // Mostrar los pedidos pendientes y sus productos
    @GetMapping("/checkout")
    public String mostrarCheckout(
            @ModelAttribute("idsPedidos") List<Integer> idsPedidos,
            Authentication authentication,
            Model model) {

        if (authentication == null) {
            return "redirect:/login";
        }

        Usuario usuario = usuarioService.buscarPorCorreo(
                authentication.getName()).orElse(null);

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

        // Agrupar los detalles de cada pedido por su identificador
        Map<Integer, List<DetallePedido>> detallesPorPedido =
                new LinkedHashMap<>();

        for (Pedido pedido : pedidos) {
            List<DetallePedido> detalles =
                    compraService.listarDetallesPedido(
                            pedido.getIdPedido());

            detallesPorPedido.put(
                    pedido.getIdPedido(), detalles);
        }

        model.addAttribute("pedidos", pedidos);
        model.addAttribute("detallesPorPedido", detallesPorPedido);

        return "pagos/checkout";
    }

    // Iniciar el pago
    @PostMapping("/iniciar")
    public String iniciarPago(
            @Valid @ModelAttribute("pagoRequest") PagoRequest pagoRequest,
            BindingResult bindingResult,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (authentication == null) {
            return "redirect:/login";
        }

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error", "Selecciona un método de pago válido.");
            return "redirect:/carrito/listado";
        }

        try {
            Usuario usuario = usuarioService.buscarPorCorreo(
                    authentication.getName()).orElse(null);

            if (usuario == null) {
                return "redirect:/login";
            }

            Session sesion = pagoService.iniciarPago(
                    pagoRequest.getIdPedido(),
                    usuario.getIdUsuario(),
                    pagoRequest.getMetodoPago());

            return "redirect:" + sesion.getUrl();

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error", ex.getMessage());

            return "redirect:/carrito/listado";

        } catch (Exception ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No fue posible iniciar el pago. Inténtalo nuevamente.");

            return "redirect:/carrito/listado";
        }
    }

    // Mostrar el resultado del pago
    @GetMapping("/resultado")
    public String resultado(
            @RequestParam(name = "session_id", required = false)
            String sessionId,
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

        Usuario usuario = usuarioService.buscarPorCorreo(
                authentication.getName()).orElse(null);

        if (usuario == null) {
            return "redirect:/login";
        }

        Pago pago = pagoService.buscarPagoPorReferencia(sessionId)
                .orElse(null);

        if (pago == null) {
            model.addAttribute("mensaje",
                    "No encontramos información para esta transacción.");
            return "pagos/resultado";
        }

        // Comprobar que el pago pertenezca al usuario
        if (!Objects.equals(
                pago.getPedido().getUsuario().getIdUsuario(),
                usuario.getIdUsuario())) {

            return "redirect:/carrito/listado";
        }

        model.addAttribute("pago", pago);
        model.addAttribute("idPedido",
                pago.getPedido().getIdPedido());
        model.addAttribute("monto", pago.getMonto());
        model.addAttribute("estadoPago", pago.getEstado().name());
        model.addAttribute("sessionId", sessionId);

        switch (pago.getEstado()) {

            case APROBADO:
                model.addAttribute("mensaje",
                        "¡Tu pago fue aprobado! Tu pedido está confirmado.");
                break;

            case RECHAZADO:
                model.addAttribute("mensaje",
                        "El pago fue rechazado o no pudo completarse. "
                        + "El pedido fue cancelado.");
                break;

            default:
                model.addAttribute("mensaje",
                        "Estamos esperando la confirmación de Stripe. "
                        + "Tu pago todavía está pendiente.");
                break;
        }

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
                "El proceso de pago fue interrumpido. "
                + "El estado del pedido debe verificarse.");

        return "pagos/cancelado";
    }
}


package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Factura;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.service.FacturaService;
import com.pejibayeraEste.service.UsuarioService;

import java.util.Objects;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.security.core.Authentication;

@Controller
@RequestMapping("/facturas")
public class FacturaController {

    private final FacturaService facturaService;
    private final UsuarioService usuarioService;

    public FacturaController(
            FacturaService facturaService,
            UsuarioService usuarioService) {

        this.facturaService = facturaService;
        this.usuarioService = usuarioService;
    }

    private boolean esAdministrador(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(authority ->
                                authority.getAuthority().equals(
                                        "ROLE_ADMINISTRADOR")
                                || authority.getAuthority().equals(
                                        "ROLE_SUPERADMINISTRADOR"));
    }

    @GetMapping("/pedido/{idPedido}")
    public String verFactura(
            @PathVariable Integer idPedido,
            Authentication authentication,
            Model model) {

        if (authentication == null) {
            return "redirect:/login";
        }

        Usuario usuario = usuarioService.buscarPorCorreo(
                authentication.getName()
        ).orElse(null);

        if (usuario == null) {
            return "redirect:/login";
        }

        Factura factura = facturaService.buscarPorPedido(idPedido);

        if (factura == null) {
            return "redirect:/carrito/listado";
        }

        if (!Objects.equals(
                factura.getPedido().getUsuario().getIdUsuario(),
                usuario.getIdUsuario())) {

            return "redirect:/";
        }

        model.addAttribute("factura", factura);

        model.addAttribute(
                "subtotalSinIva",
                facturaService.calcularSubtotalSinIva(
                        factura.getTotal())
        );

        model.addAttribute(
                "ivaIncluido",
                facturaService.calcularIvaIncluido(
                        factura.getTotal())
        );

        model.addAttribute(
                "detalles",
                facturaService.listarDetallesFactura(idPedido)
        );

        return "facturas/detalle";
    }

    @GetMapping("/pedido/{idPedido}/pdf")
    public ResponseEntity<ByteArrayResource> descargarFactura(
            @PathVariable Integer idPedido,
            Authentication authentication) {

        if (authentication == null) {
            return ResponseEntity.status(401).build();
        }

        boolean administrador = esAdministrador(authentication);

        if (!administrador) {

            Usuario usuario = usuarioService.buscarPorCorreo(
                    authentication.getName()
            ).orElse(null);

            if (usuario == null) {
                return ResponseEntity.status(401).build();
            }

            Factura factura = facturaService.buscarPorPedido(idPedido);

            if (factura == null) {
                return ResponseEntity.notFound().build();
            }

            if (!Objects.equals(
                    factura.getPedido().getUsuario().getIdUsuario(),
                    usuario.getIdUsuario())) {

                return ResponseEntity.status(403).build();
            }
        }

        Factura factura = facturaService.buscarPorPedido(idPedido);

        if (factura == null) {
            return ResponseEntity.notFound().build();
        }

        byte[] pdf = facturaService.generarPdf(idPedido);

        ByteArrayResource recurso = new ByteArrayResource(pdf);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=factura-"
                        + factura.getNumeroFactura() + ".pdf"
                )
                .contentLength(pdf.length)
                .body(recurso);
    }

    @GetMapping("/listado")
    public String listarFacturas(
            Authentication authentication,
            Model model) {

        if (authentication == null) {
            return "redirect:/login";
        }

        Usuario usuario = usuarioService.buscarPorCorreo(
                authentication.getName()
        ).orElse(null);

        if (usuario == null) {
            return "redirect:/login";
        }

        model.addAttribute(
                "facturas",
                facturaService.listarFacturasPorUsuario(
                        usuario.getIdUsuario())
        );

        return "facturas/listado";
    }

    // Listado de todas las facturas para administradores.
    @GetMapping("/admin/listado")
    public String listarFacturasAdmin(Model model) {

        model.addAttribute(
                "facturas",
                facturaService.listarFacturas()
        );

        return "facturas/listado-admin";
    }
}

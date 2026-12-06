package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.domain.Factura;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.service.FacturaService;
import com.pejibayeraEste.service.UsuarioService;
import java.util.List;
import java.util.Objects;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/facturas")
public class FacturaController {

    private final FacturaService facturaService;
    private final UsuarioService usuarioService;

    public FacturaController(FacturaService facturaService, UsuarioService usuarioService) {
        this.facturaService = facturaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping("/pedido/{idPedido}")
    public String verFactura(@PathVariable Integer idPedido,
            Authentication authentication, Model model) {
        Usuario usuario = obtenerUsuario(authentication);
        Factura factura = facturaService.buscarPorPedido(idPedido);
        if (factura == null) {
            return "redirect:/facturas/listado";
        }
        exigirPropiedadDeCliente(usuario, factura);

        model.addAttribute("factura", factura);
        model.addAttribute("subtotalSinIva", facturaService.calcularSubtotalSinIva(factura.getTotal()));
        model.addAttribute("ivaIncluido", facturaService.calcularIvaIncluido(factura.getTotal()));
        model.addAttribute("detalles", facturaService.listarDetallesFactura(idPedido));
        return "facturas/detalle";
    }

    @GetMapping("/pedido/{idPedido}/pdf")
    public ResponseEntity<ByteArrayResource> descargarFactura(
            @PathVariable Integer idPedido, Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(401).build();
        }
        Usuario usuario = usuarioService.buscarPorCorreo(authentication.getName()).orElse(null);
        if (usuario == null) {
            return ResponseEntity.status(401).build();
        }
        Factura factura = facturaService.buscarPorPedido(idPedido);
        if (factura == null) {
            return ResponseEntity.notFound().build();
        }
        if (!puedeConsultarFactura(usuario, factura)) {
            return ResponseEntity.status(403).build();
        }

        byte[] pdf = facturaService.generarPdf(idPedido);
        ByteArrayResource recurso = new ByteArrayResource(pdf);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=factura-" + factura.getNumeroFactura() + ".pdf")
                .contentLength(pdf.length)
                .body(recurso);
    }

    @GetMapping("/listado")
    public String listarFacturas(Authentication authentication, Model model) {
        Usuario usuario = obtenerUsuario(authentication);
        model.addAttribute("facturas",
                facturaService.listarFacturasPorUsuario(usuario.getIdUsuario()));
        return "facturas/listado";
    }

    @GetMapping("/admin/listado")
    public String listarFacturasAdmin(Authentication authentication, Model model) {
        Usuario usuario = obtenerUsuario(authentication);
        if (esSuperAdministrador(usuario)) {
            model.addAttribute("facturas", facturaService.listarFacturas());
        } else if (esAdministrador(usuario)) {
            Empresa empresa = usuario.getEmpresa();
            if (empresa == null || !Boolean.TRUE.equals(empresa.getActivo())) {
                throw new AccessDeniedException("El administrador no tiene una empresa activa asignada.");
            }
            model.addAttribute("facturas", facturaService.listarFacturasPorEmpresa(empresa.getIdEmpresa()));
        } else {
            throw new AccessDeniedException("No tiene permiso para consultar facturas administrativas.");
        }
        return "facturas/listado-admin";
    }

    private Usuario obtenerUsuario(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Debe iniciar sesión.");
        }
        return usuarioService.buscarPorCorreo(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("No se encontró el usuario actual."));
    }

    private boolean puedeConsultarFactura(Usuario usuario, Factura factura) {
        if (esSuperAdministrador(usuario)) {
            return true;
        }
        if (esAdministrador(usuario)) {
            Empresa empresa = usuario.getEmpresa();
            return empresa != null && Boolean.TRUE.equals(empresa.getActivo())
                    && factura.getPedido().getEmpresa() != null
                    && Objects.equals(empresa.getIdEmpresa(),
                            factura.getPedido().getEmpresa().getIdEmpresa());
        }
        return esCliente(usuario)
                && Objects.equals(factura.getPedido().getUsuario().getIdUsuario(), usuario.getIdUsuario());
    }

    private void exigirPropiedadDeCliente(Usuario usuario, Factura factura) {
        if (!esCliente(usuario)
                || !Objects.equals(factura.getPedido().getUsuario().getIdUsuario(), usuario.getIdUsuario())) {
            throw new AccessDeniedException("Solo puede consultar sus propias facturas.");
        }
    }

    private boolean esSuperAdministrador(Usuario usuario) {
        return usuario.getRol() != null
                && "Superadministrador".equalsIgnoreCase(usuario.getRol().getNombre());
    }

    private boolean esAdministrador(Usuario usuario) {
        return usuario.getRol() != null
                && "Administrador".equalsIgnoreCase(usuario.getRol().getNombre());
    }

    private boolean esCliente(Usuario usuario) {
        return usuario.getRol() != null
                && "Cliente".equalsIgnoreCase(usuario.getRol().getNombre());
    }
}

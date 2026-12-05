/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Factura;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.service.FacturaService;
import com.pejibayeraEste.service.UsuarioService;
import java.util.Objects;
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

    public FacturaController(FacturaService facturaService,
            UsuarioService usuarioService) {
        this.facturaService = facturaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping("/pedido/{idPedido}")
    public String verFactura(@PathVariable Integer idPedido,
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

        return "facturas/detalle";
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
            facturaService.listarFacturasPorUsuario(usuario.getIdUsuario())
    );

    return "facturas/listado";
}
    
    
    
    
    
    
    
}

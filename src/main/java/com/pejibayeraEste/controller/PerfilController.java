package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.service.UsuarioService;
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
@RequestMapping("/perfil")
public class PerfilController {

    private final UsuarioService usuarioService;

    public PerfilController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/listado")
    public String listado(Authentication authentication, Model model) {
        Usuario usuario = obtenerUsuarioActual(authentication);
        model.addAttribute("usuario", usuario);
        return "perfil/listado";
    }


    @PostMapping("/guardar")
    public String guardarDatos(
            @RequestParam String nombre,
            @RequestParam(required = false) String telefono,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = obtenerUsuarioActual(authentication);
        if (nombre == null || nombre.isBlank() || nombre.trim().length() > 100) {
            redirectAttributes.addFlashAttribute("error", "El nombre es obligatorio y no puede superar 100 caracteres.");
            return "redirect:/perfil/listado";
        }
        if (telefono != null && telefono.trim().length() > 20) {
            redirectAttributes.addFlashAttribute("error", "El teléfono no puede superar 20 caracteres.");
            return "redirect:/perfil/listado";
        }
        usuario.setNombre(nombre.trim());
        usuario.setTelefono(telefono == null ? null : telefono.trim());
        usuarioService.guardarUsuario(usuario);
        redirectAttributes.addFlashAttribute("todoOk", "Tus datos se actualizaron correctamente.");
        return "redirect:/perfil/listado";
    }

    @PostMapping("/preferencias")
    public String guardarPreferencias(
            @RequestParam(required = false) Boolean recibirNotificacionesPlataforma,
            @RequestParam(required = false) Boolean recibirNotificacionesCorreo,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = obtenerUsuarioActual(authentication);
        usuario.setRecibirNotificacionesPlataforma(
                Boolean.TRUE.equals(recibirNotificacionesPlataforma));
        usuario.setRecibirNotificacionesCorreo(
                Boolean.TRUE.equals(recibirNotificacionesCorreo));
        usuarioService.guardarUsuario(usuario);
        redirectAttributes.addFlashAttribute("todoOk",
                "Tus preferencias de notificación se actualizaron correctamente.");
        return "redirect:/perfil/listado";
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
}

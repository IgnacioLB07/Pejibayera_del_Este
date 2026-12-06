package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.service.NotificacionService;
import com.pejibayeraEste.service.UsuarioService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/notificaciones")
public class NotificacionController {

    private final NotificacionService notificacionService;
    private final UsuarioService usuarioService;

    public NotificacionController(
            NotificacionService notificacionService, UsuarioService usuarioService) {
        this.notificacionService = notificacionService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listado(Authentication authentication, Model model) {
        Usuario usuario = obtenerUsuarioActual(authentication);
        model.addAttribute("notificaciones",
                notificacionService.listarPorUsuario(usuario.getIdUsuario()));
        model.addAttribute("noLeidas",
                notificacionService.contarNoLeidas(usuario.getIdUsuario()));
        return "notificaciones/listado";
    }

    @PostMapping("/{idNotificacion}/lectura")
    public String cambiarLectura(
            @PathVariable Integer idNotificacion,
            @RequestParam boolean leida,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = obtenerUsuarioActual(authentication);
            notificacionService.cambiarEstadoLectura(
                    idNotificacion, usuario.getIdUsuario(), leida);
            redirectAttributes.addFlashAttribute("todoOk",
                    leida ? "Notificación marcada como leída."
                            : "Notificación marcada como no leída.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/notificaciones";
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

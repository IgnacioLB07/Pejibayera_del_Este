package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.service.AuditoriaService;
import com.pejibayeraEste.service.EmpresaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/empresa")
public class EmpresaController {

    private final EmpresaService empresaService;
    private final AuditoriaService auditoriaService;

    public EmpresaController(EmpresaService empresaService, AuditoriaService auditoriaService) {
        this.empresaService = empresaService;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/listado")
    public String listado(Model model) {
        model.addAttribute("empresas", empresaService.getEmpresas(false));
        model.addAttribute("empresa", new Empresa());
        model.addAttribute("totalEmpresas", empresaService.getEmpresas(false).size());
        return "admin/empresas";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute Empresa empresa,
            BindingResult bindingResult, RedirectAttributes redirectAttributes,
            Authentication authentication, HttpServletRequest request) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", "Revise los datos del formulario de empresa.");
            return "redirect:/admin/empresas";
        }
        try {
            boolean nueva = empresa.getIdEmpresa() == null;
            Empresa guardada = empresaService.save(empresa);
            String estado = Boolean.TRUE.equals(guardada.getActivo()) ? "activa" : "suspendida";
            auditoriaService.registrar(
                    authentication != null ? authentication.getName() : "desconocido",
                    nueva ? "Crear empresa" : "Editar empresa",
                    "Empresa: " + guardada.getNombre() + "; estado: " + estado,
                    request.getRemoteAddr(), guardada.getIdEmpresa());
            redirectAttributes.addFlashAttribute("todoOk", "La empresa se guardó correctamente.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error",
                    "No fue posible guardar la empresa. Verifique los datos e inténtelo nuevamente.");
        }
        return "redirect:/admin/empresas";
    }

    @PostMapping("/eliminar")
    public String eliminar(@RequestParam Integer idEmpresa,
            RedirectAttributes redirectAttributes, Authentication authentication,
            HttpServletRequest request) {
        try {
            Empresa empresa = empresaService.getEmpresa(idEmpresa)
                    .orElseThrow(() -> new IllegalArgumentException("La empresa no existe."));
            String nombre = empresa.getNombre();
            empresaService.delete(idEmpresa);
            auditoriaService.registrar(
                    authentication != null ? authentication.getName() : "desconocido",
                    "Eliminar empresa", "Empresa: " + nombre,
                    request.getRemoteAddr(), idEmpresa);
            redirectAttributes.addFlashAttribute("todoOk", "La empresa se eliminó correctamente.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/empresas";
    }
}

package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.DetallePedido;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.repository.DetallePedidoRepository;
import com.pejibayeraEste.service.SuperAdminService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.domain.Rol;
import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.repository.PedidoRepository;
import com.pejibayeraEste.service.UsuarioService;
import com.pejibayeraEste.service.EmpresaService;
import com.pejibayeraEste.repository.RolRepository;
import com.pejibayeraEste.repository.UsuarioRepository;
import com.pejibayeraEste.service.AuditoriaService;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
@Validated
public class SuperAdminController {

    private final EmpresaService empresaService;
    private final SuperAdminService superAdminService;
    private final DetallePedidoRepository detallePedidoRepository;
    private final UsuarioService usuarioService;
    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;
    private final AuditoriaService auditoriaService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("totalClientes", superAdminService.contarClientes());
        model.addAttribute("totalEmpresas", superAdminService.contarEmpresas());
        model.addAttribute("totalOrdenes", superAdminService.contarOrdenes());
        model.addAttribute("totalVentas", superAdminService.sumarVentas());
        return "admin/dashboard";
    }

    @GetMapping("/pedidos/clientes")
    public String pedidosClientes(Model model) {
        List<Pedido> pedidos = superAdminService.listarPedidosClientes();
        model.addAttribute("filas", construirFilas(pedidos, true));
        return "admin/pedidos-clientes";
    }

    @GetMapping("/pedidos/empresas")
    public String pedidosEmpresas(Model model) {
        List<Pedido> pedidos = superAdminService.listarPedidosEmpresas();
        model.addAttribute("filas", construirFilas(pedidos, false));
        return "admin/pedidos-empresas";
    }

    private List<Map<String, Object>> construirFilas(List<Pedido> pedidos, boolean esCliente) {
        List<Map<String, Object>> filas = new ArrayList<>();
        for (Pedido p : pedidos) {
            Map<String, Object> fila = new HashMap<>();
            fila.put("idPedido", p.getIdPedido());
            fila.put("total", p.getTotal());
            fila.put("nombre", esCliente
                    ? (p.getUsuario() != null ? p.getUsuario().getNombre() + " " + p.getUsuario().getApellido() : "N/A")
                    : (p.getEmpresa() != null ? p.getEmpresa().getNombre() : "N/A"));

            List<DetallePedido> detalles = detallePedidoRepository.findByPedido_IdPedido(p.getIdPedido());
            String articulos = "Sin artículos";
            if (!detalles.isEmpty()) {
                DetallePedido d = detalles.get(0);
                articulos = d.getCantidad() + " x " + (d.getProducto() != null ? d.getProducto().getNombre() : "Producto");
                if (detalles.size() > 1) {
                    articulos += " (+" + (detalles.size() - 1) + " más)";
                }
            }
            fila.put("articulos", articulos);
            filas.add(fila);
        }
        return filas;
    }

    @GetMapping("/empresas")
    public String empresas(Model model) {
        model.addAttribute("empresas", empresaService.getEmpresas(false));
        model.addAttribute("empresa", new Empresa());
        return "admin/empresas";
    }

    @PostMapping("/empresas/guardar")
    public String guardarEmpresa(
            @Valid @ModelAttribute Empresa empresa,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            HttpServletRequest request) {

        if (bindingResult.hasErrors()) {
            String mensaje = bindingResult.getFieldError() != null
                    ? bindingResult.getFieldError().getDefaultMessage()
                    : "Revise los datos del formulario.";
            redirectAttributes.addFlashAttribute("error", mensaje);
            return "redirect:/admin/empresas";
        }

        try {
            boolean esNuevo = empresa.getIdEmpresa() == null;
            empresaService.save(empresa);

            auditoriaService.registrar(
                    authentication.getName(),
                    esNuevo ? "Crear Empresa" : "Editar Empresa",
                    "Empresa: " + empresa.getNombre(),
                    request.getRemoteAddr()
            );

            redirectAttributes.addFlashAttribute("todoOk", "Empresa guardada correctamente.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "No se pudo guardar la empresa.");
        }
        return "redirect:/admin/empresas";
    }

    @PostMapping("/empresas/eliminar")
    public String eliminarEmpresa(
            @RequestParam Integer idEmpresa,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            HttpServletRequest request) {

        try {
            Empresa empresa = empresaService.getEmpresa(idEmpresa).orElse(null);
            String nombre = empresa != null ? empresa.getNombre() : "ID " + idEmpresa;

            empresaService.delete(idEmpresa);

            // Registro de auditoría
            auditoriaService.registrar(
                    authentication.getName(),
                    "Eliminar Empresa",
                    "Empresa: " + nombre,
                    request.getRemoteAddr()
            );

            redirectAttributes.addFlashAttribute("todoOk", "Empresa eliminada correctamente.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "No se pudo eliminar la empresa.");
        }
        return "redirect:/admin/empresas";
    }

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", usuarioService.listarUsuarios());
        model.addAttribute("roles", rolRepository.findAll());
        model.addAttribute("empresas", empresaService.getEmpresas(false));
        model.addAttribute("usuario", new Usuario());
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/guardar")
    public String guardarUsuario(
            @RequestParam Integer idUsuario,
            @RequestParam(required = false) Integer idRol,
            @RequestParam(required = false) Integer idEmpresa,
            @RequestParam @NotBlank String nombre,
            @RequestParam @NotBlank String apellido,
            @RequestParam @Email String correo,
            @RequestParam(required = false) String telefono,
            @RequestParam(defaultValue = "true") Boolean activo,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            HttpServletRequest request) {

        if (nombre == null || nombre.isBlank() || apellido == null || apellido.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "El nombre y el apellido son obligatorios.");
            return "redirect:/admin/usuarios";
        }

        if (correo == null || !correo.contains("@")) {
            redirectAttributes.addFlashAttribute("error", "El correo no tiene un formato válido.");
            return "redirect:/admin/usuarios";
        }

        try {
            Usuario usuario = usuarioService.buscarUsuario(idUsuario)
                    .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

            usuario.setNombre(nombre.trim());
            usuario.setApellido(apellido.trim());
            usuario.setCorreo(correo.trim());
            usuario.setTelefono(telefono);
            usuario.setActivo(activo);

            if (idRol != null) {
                Rol rol = rolRepository.findById(idRol).orElse(null);
                usuario.setRol(rol);
            }
            if (idEmpresa != null) {
                Empresa empresa = empresaService.getEmpresa(idEmpresa).orElse(null);
                usuario.setEmpresa(empresa);
            } else {
                usuario.setEmpresa(null);
            }

            usuarioService.guardarUsuario(usuario);

            auditoriaService.registrar(
                    authentication.getName(),
                    "Editar Usuario",
                    "Usuario: " + usuario.getCorreo(),
                    request.getRemoteAddr()
            );

            redirectAttributes.addFlashAttribute("todoOk", "Usuario actualizado correctamente.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "No se pudo actualizar el usuario.");
        }
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/consultas-empresas")
    public String consultasEmpresas(Model model) {
        List<Empresa> empresas = empresaService.getEmpresas(false);
        List<Map<String, Object>> resumen = new ArrayList<>();

        for (Empresa emp : empresas) {
            Map<String, Object> fila = new HashMap<>();
            fila.put("nombre", emp.getNombre());
            fila.put("clientes", usuarioRepository.countByEmpresa_IdEmpresaAndRol_Nombre(
                    emp.getIdEmpresa(), "Cliente"));
            fila.put("pedidos", pedidoRepository.countByEmpresa_IdEmpresa(emp.getIdEmpresa()));
            fila.put("ventas", pedidoRepository.sumTotalByEmpresa(emp.getIdEmpresa()));
            resumen.add(fila);
        }

        model.addAttribute("resumenEmpresas", resumen);
        return "admin/consultas-empresas";
    }

    @GetMapping("/auditoria")
    public String auditoria(Model model) {
        model.addAttribute("registros", auditoriaService.listarTodo());
        return "admin/auditoria";
    }
}

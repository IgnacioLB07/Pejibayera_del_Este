package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.DetallePedido;
import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Rol;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.repository.DetallePedidoRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import com.pejibayeraEste.repository.RolRepository;
import com.pejibayeraEste.service.AuditoriaService;
import com.pejibayeraEste.service.EmpresaService;
import com.pejibayeraEste.service.SuperAdminService;
import com.pejibayeraEste.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
@RequestMapping("/admin")
public class SuperAdminController {

    private final EmpresaService empresaService;
    private final SuperAdminService superAdminService;
    private final DetallePedidoRepository detallePedidoRepository;
    private final UsuarioService usuarioService;
    private final RolRepository rolRepository;
    private final PedidoRepository pedidoRepository;
    private final AuditoriaService auditoriaService;

    // Constructor para inyectar las dependencias
    public SuperAdminController(
            EmpresaService empresaService,
            SuperAdminService superAdminService,
            DetallePedidoRepository detallePedidoRepository,
            UsuarioService usuarioService,
            RolRepository rolRepository,
            PedidoRepository pedidoRepository,
            AuditoriaService auditoriaService) {

        this.empresaService = empresaService;
        this.superAdminService = superAdminService;
        this.detallePedidoRepository = detallePedidoRepository;
        this.usuarioService = usuarioService;
        this.rolRepository = rolRepository;
        this.pedidoRepository = pedidoRepository;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("totalClientes", superAdminService.contarClientes());
        model.addAttribute("totalEmpresas", superAdminService.contarEmpresas());
        model.addAttribute("totalOrdenes", superAdminService.contarOrdenes());
        model.addAttribute("totalVentas", superAdminService.sumarVentas());
        model.addAttribute("resumenEmpresas", construirResumenEmpresas());

        return "admin/dashboard";
    }

    @GetMapping("/pedidos/clientes")
    public String pedidosClientes(Model model) {
        model.addAttribute("filas",
                construirFilas(superAdminService.listarPedidosClientes(), true));

        return "admin/pedidos-clientes";
    }

    @GetMapping("/pedidos/empresas")
    public String pedidosEmpresas(Model model) {
        model.addAttribute("filas",
                construirFilas(superAdminService.listarPedidosEmpresas(), false));

        return "admin/pedidos-empresas";
    }

    private List<Map<String, Object>> construirFilas(
            List<Pedido> pedidos, boolean esCliente) {

        List<Map<String, Object>> filas = new ArrayList<>();

        for (Pedido pedido : pedidos) {
            Map<String, Object> fila = new HashMap<>();

            fila.put("idPedido", pedido.getIdPedido());
            fila.put("total", pedido.getTotal());
            fila.put("estado", pedido.getEstado());

            fila.put("nombre", esCliente
                    ? (pedido.getUsuario() != null
                    ? pedido.getUsuario().getNombre() + " "
                    + pedido.getUsuario().getApellido()
                    : "N/A")
                    : (pedido.getEmpresa() != null
                    ? pedido.getEmpresa().getNombre()
                    : "N/A"));

            List<DetallePedido> detalles
                    = detallePedidoRepository.findByPedido_IdPedido(
                            pedido.getIdPedido());

            String articulos = "Sin artículos";

            if (!detalles.isEmpty()) {
                DetallePedido primero = detalles.get(0);

                articulos = primero.getCantidad() + " x "
                        + (primero.getProducto() != null
                        ? primero.getProducto().getNombre()
                        : "Producto");

                if (detalles.size() > 1) {
                    articulos += " (+"
                            + (detalles.size() - 1) + " más)";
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
            boolean nueva = empresa.getIdEmpresa() == null;

            Empresa guardada = empresaService.save(empresa);

            auditoriaService.registrar(
                    authentication.getName(),
                    nueva ? "Crear empresa" : "Editar empresa",
                    "Empresa: " + guardada.getNombre(),
                    request.getRemoteAddr(),
                    guardada.getIdEmpresa());

            redirectAttributes.addFlashAttribute(
                    "todoOk", "Empresa guardada correctamente.");

        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute(
                    "error", "No se pudo guardar la empresa: " + ex.getMessage());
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
            Empresa empresa = empresaService.getEmpresa(idEmpresa)
                    .orElseThrow(()
                            -> new IllegalArgumentException("La empresa no existe."));

            String nombre = empresa.getNombre();

            empresaService.delete(idEmpresa);

            auditoriaService.registrar(
                    authentication.getName(),
                    "Eliminar empresa",
                    "Empresa: " + nombre,
                    request.getRemoteAddr(),
                    idEmpresa);

            redirectAttributes.addFlashAttribute(
                    "todoOk", "Empresa eliminada correctamente.");

        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute(
                    "error", "No se pudo eliminar la empresa: " + ex.getMessage());
        }

        return "redirect:/admin/empresas";
    }

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", usuarioService.listarUsuarios());
        model.addAttribute("roles", rolRepository.findAll());
        model.addAttribute("empresas", empresaService.getEmpresas(true));
        model.addAttribute("usuario", new Usuario());

        return "admin/usuarios";
    }

    @PostMapping("/usuarios/guardar")
    public String guardarUsuario(
            @RequestParam Integer idUsuario,
            @RequestParam(required = false) Integer idRol,
            @RequestParam(required = false) Integer idEmpresa,
            @RequestParam String nombre,
            @RequestParam String apellido,
            @RequestParam String correo,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) Boolean activo,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            HttpServletRequest request) {

        try {
            if (nombre == null || nombre.isBlank()
                    || apellido == null || apellido.isBlank()) {

                throw new IllegalArgumentException(
                        "El nombre y el apellido son obligatorios.");
            }

            String correoNormalizado = correo == null
                    ? "" : correo.trim().toLowerCase();

            if (!correoNormalizado.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

                throw new IllegalArgumentException(
                        "El correo no tiene un formato válido.");
            }

            Usuario usuario = usuarioService.buscarUsuario(idUsuario)
                    .orElseThrow(()
                            -> new IllegalArgumentException("Usuario no encontrado."));

            Usuario correoExistente
                    = usuarioService.buscarPorCorreo(correoNormalizado).orElse(null);

            if (correoExistente != null
                    && !correoExistente.getIdUsuario().equals(idUsuario)) {

                throw new IllegalArgumentException(
                        "Ya existe otro usuario con ese correo.");
            }

            Rol rol = idRol != null
                    ? rolRepository.findById(idRol).orElse(null)
                    : usuario.getRol();

            if (rol == null) {
                throw new IllegalArgumentException(
                        "Debe seleccionar un rol válido.");
            }

            String nombreRol = rol.getNombre();
            Empresa empresaAsignada = null;

            if ("Administrador".equalsIgnoreCase(nombreRol)) {

                if (idEmpresa == null) {
                    throw new IllegalArgumentException(
                            "Todo administrador debe tener una empresa asignada.");
                }

                empresaAsignada = empresaService.getEmpresa(idEmpresa)
                        .orElseThrow(()
                                -> new IllegalArgumentException(
                                        "La empresa seleccionada no existe."));

                if (!Boolean.TRUE.equals(empresaAsignada.getActivo())) {
                    throw new IllegalArgumentException(
                            "No se puede asignar un administrador a una empresa suspendida.");
                }

            } else if (!"Cliente".equalsIgnoreCase(nombreRol)
                    && !"Superadministrador".equalsIgnoreCase(nombreRol)) {

                throw new IllegalArgumentException(
                        "El rol seleccionado no está contemplado en el sistema.");
            }

            usuario.setNombre(nombre.trim());
            usuario.setApellido(apellido.trim());
            usuario.setCorreo(correoNormalizado);
            usuario.setTelefono(telefono == null ? null : telefono.trim());
            usuario.setRol(rol);
            usuario.setEmpresa(empresaAsignada);

            // Checkbox desmarcado = usuario desactivado.
            usuario.setActivo(Boolean.TRUE.equals(activo));

            usuarioService.guardarUsuario(usuario);

            auditoriaService.registrar(
                    authentication.getName(),
                    "Editar usuario",
                    "Usuario: " + usuario.getCorreo() + "; rol: " + nombreRol,
                    request.getRemoteAddr(),
                    empresaAsignada != null
                            ? empresaAsignada.getIdEmpresa()
                            : null);

            redirectAttributes.addFlashAttribute(
                    "todoOk", "Usuario actualizado correctamente.");

        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }

        return "redirect:/admin/usuarios";
    }

    @GetMapping("/consultas-empresas")
    public String consultasEmpresas(Model model) {
        model.addAttribute("resumenEmpresas", construirResumenEmpresas());

        return "admin/consultas-empresas";
    }

    private List<Map<String, Object>> construirResumenEmpresas() {
        List<Empresa> empresas = empresaService.getEmpresas(false);

        List<Map<String, Object>> resumen = new ArrayList<>();

        for (Empresa empresa : empresas) {
            Map<String, Object> fila = new HashMap<>();

            fila.put("idEmpresa", empresa.getIdEmpresa());
            fila.put("nombre", empresa.getNombre());
            fila.put("activo", empresa.getActivo());

            // Los clientes se cuentan por sus compras en cada empresa.
            fila.put("clientes",
                    pedidoRepository.countClientesUnicosPorEmpresa(
                            empresa.getIdEmpresa()));

            fila.put("pedidos",
                    pedidoRepository.countByEmpresa_IdEmpresa(
                            empresa.getIdEmpresa()));

            fila.put("ventas",
                    pedidoRepository.sumTotalByEmpresa(
                            empresa.getIdEmpresa()));

            resumen.add(fila);
        }

        return resumen;
    }

    @GetMapping("/auditoria")
    public String auditoria(Model model) {
        model.addAttribute("registros", auditoriaService.listarTodo());

        return "admin/auditoria";
    }
}

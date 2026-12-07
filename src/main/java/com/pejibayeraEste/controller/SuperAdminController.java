
package com.pejibayeraEste.controller;

import com.pejibayeraEste.domain.DetallePedido;
import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Rol;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.repository.DetallePedidoRepository;
import com.pejibayeraEste.repository.RolRepository;
import com.pejibayeraEste.service.AuditoriaService;
import com.pejibayeraEste.service.EmpresaService;
import com.pejibayeraEste.service.SuperAdminService;
import com.pejibayeraEste.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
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
    private final AuditoriaService auditoriaService;

    // Constructor para inyectar las dependencias.
    public SuperAdminController(
            EmpresaService empresaService,
            SuperAdminService superAdminService,
            DetallePedidoRepository detallePedidoRepository,
            UsuarioService usuarioService,
            RolRepository rolRepository,
            AuditoriaService auditoriaService) {

        this.empresaService = empresaService;
        this.superAdminService = superAdminService;
        this.detallePedidoRepository = detallePedidoRepository;
        this.usuarioService = usuarioService;
        this.rolRepository = rolRepository;
        this.auditoriaService = auditoriaService;
    }

    // Dashboard general del Superadministrador.
    @GetMapping("/dashboard")
    public String dashboard(Model model) {

        model.addAttribute("totalClientes",
                superAdminService.contarClientes());

        model.addAttribute("totalOrdenes",
                superAdminService.contarOrdenes());

        model.addAttribute("totalVentas",
                superAdminService.sumarVentas());

        return "admin/dashboard";
    }

    // Listado global de pedidos realizados por clientes.
    @GetMapping("/pedidos/clientes")
    public String pedidosClientes(Model model) {

        model.addAttribute("filas",
                construirFilas(superAdminService.listarPedidosClientes()));

        return "admin/pedidos-clientes";
    }

    // Construye la información que se muestra en el listado de pedidos.
    private List<Map<String, Object>> construirFilas(List<Pedido> pedidos) {

        List<Map<String, Object>> filas = new ArrayList<>();

        for (Pedido pedido : pedidos) {

            Map<String, Object> fila = new HashMap<>();

            fila.put("idPedido", pedido.getIdPedido());
            fila.put("total", pedido.getTotal());
            fila.put("estado", pedido.getEstado());

            // Nombre del cliente que realizó el pedido.
            fila.put("nombre",
                    pedido.getUsuario() != null
                    ? pedido.getUsuario().getNombre() + " "
                    + pedido.getUsuario().getApellido()
                    : "N/A");

            // Consulta los artículos asociados al pedido.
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

    // Listado de usuarios y roles.
    @GetMapping("/usuarios")
    public String usuarios(Model model) {

        model.addAttribute("usuarios",
                usuarioService.listarUsuarios());

        model.addAttribute("roles",
                rolRepository.findAll());

        // Se conservan las empresas activas únicamente para
        // asignar la relación interna de un Administrador.
        model.addAttribute("empresas",
                empresaService.getEmpresas(true));

        model.addAttribute("usuario", new Usuario());

        return "admin/usuarios";
    }

    // Actualización de los datos y el rol de un usuario.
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

            // Validar nombre y apellido.
            if (nombre == null || nombre.isBlank()
                    || apellido == null || apellido.isBlank()) {

                throw new IllegalArgumentException(
                        "El nombre y el apellido son obligatorios.");
            }

            // Normalizar y validar correo.
            String correoNormalizado = correo == null
                    ? "" : correo.trim().toLowerCase();

            if (!correoNormalizado.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

                throw new IllegalArgumentException(
                        "El correo no tiene un formato válido.");
            }

            // Buscar al usuario que se desea modificar.
            Usuario usuario = usuarioService.buscarUsuario(idUsuario)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Usuario no encontrado."));

            // Evitar correos duplicados.
            Usuario correoExistente
                    = usuarioService.buscarPorCorreo(correoNormalizado)
                            .orElse(null);

            if (correoExistente != null
                    && !correoExistente.getIdUsuario().equals(idUsuario)) {

                throw new IllegalArgumentException(
                        "Ya existe otro usuario con ese correo.");
            }

            // Obtener el rol seleccionado.
            Rol rol = idRol != null
                    ? rolRepository.findById(idRol).orElse(null)
                    : usuario.getRol();

            if (rol == null) {
                throw new IllegalArgumentException(
                        "Debe seleccionar un rol válido.");
            }

            String nombreRol = rol.getNombre();

            Empresa empresaAsignada = null;

            // Un Administrador necesita una empresa asociada
            // para conservar las restricciones de sus operaciones.
            if ("Administrador".equalsIgnoreCase(nombreRol)) {

                if (idEmpresa == null) {
                    throw new IllegalArgumentException(
                            "Todo administrador debe tener una empresa asignada.");
                }

                empresaAsignada = empresaService.getEmpresa(idEmpresa)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La empresa seleccionada no existe."));

                if (!Boolean.TRUE.equals(empresaAsignada.getActivo())) {
                    throw new IllegalArgumentException(
                            "No se puede asignar un administrador "
                            + "a una empresa suspendida.");
                }

            } else if (!"Cliente".equalsIgnoreCase(nombreRol)
                    && !"Superadministrador".equalsIgnoreCase(nombreRol)) {

                throw new IllegalArgumentException(
                        "El rol seleccionado no está contemplado en el sistema.");
            }

            // Actualizar información personal.
            usuario.setNombre(nombre.trim());
            usuario.setApellido(apellido.trim());
            usuario.setCorreo(correoNormalizado);
            usuario.setTelefono(
                    telefono == null ? null : telefono.trim());

            // Actualizar rol y relación interna.
            usuario.setRol(rol);
            usuario.setEmpresa(empresaAsignada);

            // Checkbox desmarcado = usuario desactivado.
            usuario.setActivo(Boolean.TRUE.equals(activo));

            usuarioService.guardarUsuario(usuario);

            // Registrar la modificación en la auditoría.
            auditoriaService.registrar(
                    authentication.getName(),
                    "Editar usuario",
                    "Usuario: " + usuario.getCorreo()
                    + "; rol: " + nombreRol,
                    request.getRemoteAddr(),
                    empresaAsignada != null
                    ? empresaAsignada.getIdEmpresa()
                    : null);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    "Usuario actualizado correctamente.");

        } catch (RuntimeException ex) {

            redirectAttributes.addFlashAttribute(
                    "error", ex.getMessage());
        }

        return "redirect:/admin/usuarios";
    }

    // Consultar los registros de auditoría.
    @GetMapping("/auditoria")
    public String auditoria(Model model) {

        model.addAttribute("registros",
                auditoriaService.listarTodo());

        return "admin/auditoria";
    }
}

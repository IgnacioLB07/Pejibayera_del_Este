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

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class SuperAdminController {

    private final SuperAdminService superAdminService;
    private final DetallePedidoRepository detallePedidoRepository;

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
}
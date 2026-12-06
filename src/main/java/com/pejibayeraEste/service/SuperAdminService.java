
package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.repository.EmpresaRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import com.pejibayeraEste.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SuperAdminService {

    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final PedidoRepository pedidoRepository;

    public SuperAdminService(
            UsuarioRepository usuarioRepository,
            EmpresaRepository empresaRepository,
            PedidoRepository pedidoRepository) {

        this.usuarioRepository = usuarioRepository;
        this.empresaRepository = empresaRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional(readOnly = true)
    public long contarClientes() {
        return usuarioRepository.countByRol_Nombre("Cliente");
    }

    @Transactional(readOnly = true)
    public long contarEmpresas() {
        return empresaRepository.count();
    }

    @Transactional(readOnly = true)
    public long contarOrdenes() {
        return pedidoRepository.count();
    }

    @Transactional(readOnly = true)
    public BigDecimal sumarVentas() {
        BigDecimal total = pedidoRepository.sumTotal();
        return total != null ? total : BigDecimal.ZERO;
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarPedidosClientes() {
        return pedidoRepository.findByUsuario_Rol_NombreOrderByFechaDesc("Cliente");
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarPedidosEmpresas() {
        return pedidoRepository.findAllByOrderByFechaDesc();
    }
}

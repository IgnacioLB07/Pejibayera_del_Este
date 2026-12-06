package com.pejibayeraEste.repository;

import com.pejibayeraEste.domain.HistorialEstadoPedido;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HistorialEstadoPedidoRepository
        extends JpaRepository<HistorialEstadoPedido, Integer> {

    List<HistorialEstadoPedido> findByPedido_IdPedidoOrderByFechaCambioAsc(Integer idPedido);
}

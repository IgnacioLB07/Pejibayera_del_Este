package com.pejibayeraEste.repository;

import com.pejibayeraEste.domain.Pedido;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    List<Pedido> findByUsuario_IdUsuarioOrderByFechaDesc(Integer idUsuario);

    List<Pedido> findByEmpresa_IdEmpresaOrderByFechaDesc(Integer idEmpresa);

    List<Pedido> findByEstadoOrderByFechaDesc(String estado);

    List<Pedido> findAllByOrderByFechaDesc();

    Optional<Pedido> findByIdPedidoAndUsuario_IdUsuario(Integer idPedido, Integer idUsuario);

    Optional<Pedido> findByIdPedidoAndEmpresa_IdEmpresa(Integer idPedido, Integer idEmpresa);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.idPedido = :idPedido")
    Optional<Pedido> buscarPedidoParaActualizar(@Param("idPedido") Integer idPedido);

    @Query("SELECT COALESCE(SUM(p.total), 0) FROM Pedido p "
            + "WHERE LOWER(p.estado) NOT IN ('pendiente', 'cancelado')")
    BigDecimal sumTotal();

    List<Pedido> findByUsuario_Rol_NombreOrderByFechaDesc(String nombreRol);

    long countByEmpresa_IdEmpresa(Integer idEmpresa);

    @Query("SELECT COALESCE(SUM(p.total), 0) FROM Pedido p "
            + "WHERE p.empresa.idEmpresa = :idEmpresa "
            + "AND LOWER(p.estado) NOT IN ('pendiente', 'cancelado')")
    BigDecimal sumTotalByEmpresa(@Param("idEmpresa") Integer idEmpresa);

    @Query("SELECT COUNT(DISTINCT p.usuario.idUsuario) FROM Pedido p "
            + "WHERE p.empresa.idEmpresa = :idEmpresa "
            + "AND LOWER(p.usuario.rol.nombre) = 'cliente'")
    long countClientesUnicosPorEmpresa(@Param("idEmpresa") Integer idEmpresa);
}

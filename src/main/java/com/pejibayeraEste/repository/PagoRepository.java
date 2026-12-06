package com.pejibayeraEste.repository;

import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Pago;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Integer> {

    Optional<Pago> findByPedido_IdPedido(Integer idPedido);

    List<Pago> findByEstado(EstadoPago estado);

    List<Pago> findByPedido_Usuario_IdUsuarioOrderByFechaCreacionDesc(
            Integer idUsuario);

    Optional<Pago> findByReferenciaTransaccion(String referenciaTransaccion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pago p WHERE p.referenciaTransaccion = :referencia")
    Optional<Pago> buscarPorReferenciaParaActualizar(
            @Param("referencia") String referencia);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pago p WHERE p.pedido.idPedido = :idPedido")
    Optional<Pago> buscarPorPedidoParaActualizar(
            @Param("idPedido") Integer idPedido);
}

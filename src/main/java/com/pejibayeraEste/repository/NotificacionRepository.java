package com.pejibayeraEste.repository;

import com.pejibayeraEste.domain.Notificacion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Integer> {

    @EntityGraph(attributePaths = {"pedido"})
    List<Notificacion> findByUsuario_IdUsuarioOrderByFechaCreacionDesc(Integer idUsuario);

    Optional<Notificacion> findByIdNotificacionAndUsuario_IdUsuario(
            Integer idNotificacion, Integer idUsuario);

    long countByUsuario_IdUsuarioAndLeidaFalse(Integer idUsuario);
}

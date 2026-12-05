/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.pejibayeraEste.repository;

import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.EstadoPago;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagoRepository extends JpaRepository<Pago, Integer> {

    Optional<Pago> findByPedido_IdPedido(Integer idPedido);

    List<Pago> findByEstado(EstadoPago estado);

    List<Pago> findByPedido_Usuario_IdUsuarioOrderByFechaCreacionDesc(
            Integer idUsuario);

    Optional<Pago> findByReferenciaTransaccion(String referenciaTransaccion);

}

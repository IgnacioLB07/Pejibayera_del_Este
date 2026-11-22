/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.pejibayeraEste.repository;

import com.pejibayeraEste.domain.Factura;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacturaRepository
        extends JpaRepository<Factura, Integer> {

    Optional<Factura> findByPedido_IdPedido(Integer idPedido);

    Optional<Factura> findByNumeroFactura(String numeroFactura);

    List<Factura> findAllByOrderByFechaEmisionDesc();

    boolean existsByPedido_IdPedido(Integer idPedido);
    
    List<Factura> findByPedido_Usuario_IdUsuarioOrderByFechaEmisionDesc(
        Integer idUsuario);
}

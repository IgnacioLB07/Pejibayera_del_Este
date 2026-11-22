/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Factura;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.Pedido;

import com.pejibayeraEste.repository.FacturaRepository;
import com.pejibayeraEste.repository.PagoRepository;
import com.pejibayeraEste.repository.PedidoRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FacturaService {

    private final FacturaRepository facturaRepository;
    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;

    public FacturaService(
            FacturaRepository facturaRepository,
            PedidoRepository pedidoRepository,
            PagoRepository pagoRepository) {

        this.facturaRepository = facturaRepository;
        this.pedidoRepository = pedidoRepository;
        this.pagoRepository = pagoRepository;
    }

    // Generar factura después de aprobar el pago
    public Factura generarFactura(Integer idPedido) {

        // Evitar facturas duplicadas
        if (facturaRepository.existsByPedido_IdPedido(idPedido)) {

            return facturaRepository
                    .findByPedido_IdPedido(idPedido)
                    .orElseThrow();
        }

        // Buscar el pedido
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                "No se encontró el pedido."));

        // Verificar que exista un pago aprobado
        Pago pago = pagoRepository
                .findByPedido_IdPedido(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                "El pedido no tiene un pago registrado."));

        if (pago.getEstado() != EstadoPago.APROBADO) {
            throw new IllegalStateException(
                    "No se puede generar una factura sin un pago aprobado.");
        }

        // Crear la factura
        Factura factura = new Factura();

        factura.setPedido(pedido);
        factura.setTotal(pedido.getTotal());

        // Número único de factura
        factura.setNumeroFactura(
                "FAC-" + pedido.getIdPedido()
        );

        factura.setEstado("Emitida");

        return facturaRepository.save(factura);
    }

    // Buscar factura por pedido
    @Transactional(readOnly = true)
    public Factura buscarPorPedido(Integer idPedido) {

        return facturaRepository
                .findByPedido_IdPedido(idPedido)
                .orElse(null);
    }

    // Buscar factura por su número
    @Transactional(readOnly = true)
    public Factura buscarPorNumero(String numeroFactura) {

        return facturaRepository
                .findByNumeroFactura(numeroFactura)
                .orElseThrow(() -> new IllegalArgumentException(
                "No se encontró la factura."));
    }

    // Listar todas las facturas
    @Transactional(readOnly = true)
    public List<Factura> listarFacturas() {

        return facturaRepository
                .findAllByOrderByFechaEmisionDesc();
    }

    @Transactional(readOnly = true)
public List<Factura> listarFacturasPorUsuario(Integer idUsuario) {
    return facturaRepository
            .findByPedido_Usuario_IdUsuarioOrderByFechaEmisionDesc(idUsuario);
}
    
    
    
}

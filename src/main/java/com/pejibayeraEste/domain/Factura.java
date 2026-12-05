/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.pejibayeraEste.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "factura")
@Getter
@Setter
@NoArgsConstructor
public class Factura {
      @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_factura")
    private Integer idFactura;

    @Column(name = "numero_factura",
            nullable = false, unique = true, length = 50)
    private String numeroFactura;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pedido", nullable = false, unique = true)
    private Pedido pedido;

    @NotNull
    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision;

    @Column(name = "estado", nullable = false, length = 30)
    private String estado = "Emitida";

    @PrePersist
    public void establecerValoresIniciales() {

        if (fechaEmision == null) {
            fechaEmision = LocalDateTime.now();
        }

        if (estado == null || estado.isBlank()) {
            estado = "Emitida";
        }
    }
    

    
    
    
}

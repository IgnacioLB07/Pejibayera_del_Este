
package com.pejibayeraEste.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "factura")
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

    // Constructor vacío requerido por JPA
    public Factura() {
    }

    // Getters

    public Integer getIdFactura() {
        return this.idFactura;
    }

    public String getNumeroFactura() {
        return this.numeroFactura;
    }

    public Pedido getPedido() {
        return this.pedido;
    }

    public BigDecimal getTotal() {
        return this.total;
    }

    public LocalDateTime getFechaEmision() {
        return this.fechaEmision;
    }

    public String getEstado() {
        return this.estado;
    }

    // Setters

    public void setIdFactura(Integer idFactura) {
        this.idFactura = idFactura;
    }

    public void setNumeroFactura(String numeroFactura) {
        this.numeroFactura = numeroFactura;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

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

package com.pejibayeraEste.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "auditoria")
@Getter
@Setter
@NoArgsConstructor
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_auditoria")
    private Integer idAuditoria;

    @Column(name = "id_empresa")
    private Integer idEmpresa;

    @Column(name = "usuario", length = 150)
    private String usuario;

    @Column(name = "accion", nullable = false, length = 250)
    private String accion;

    @Column(name = "detalle", length = 500)
    private String detalle;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Column(name = "ip", length = 50)
    private String ip;

    @PrePersist
    public void establecerFecha() {
        if (fecha == null) {
            fecha = LocalDateTime.now();
        }
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public void setAccion(String accion) {
        this.accion = accion;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public void setIdEmpresa(Integer idEmpresa) {
        this.idEmpresa = idEmpresa;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

}

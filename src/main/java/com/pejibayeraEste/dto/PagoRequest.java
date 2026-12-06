/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.pejibayeraEste.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PagoRequest {

    @NotNull
    private Integer idPedido;

    @NotBlank
    private String metodoPago;

    // Identificador de la sesión de pago de la pasarela.
    private String referenciaTransaccion;

    public Integer getIdPedido() {
        return this.idPedido;
    }

    public String getMetodoPago() {
        return this.metodoPago;
    }
    
    
    
}

package com.example.sonido_vivo_pedido.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetallePedidoResponse {

    private Long id;
    private Long productoId;
    private Integer cantidad;
    private Integer precioUnitario;
    private Integer subtotal;
}
package com.example.sonido_vivo_pedido.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PedidoResponse {

    private Long id;
    private Long clienteId;
    private LocalDateTime fechaPedido;
    private String estado;
    private String tipoEntrega;
    private String direccionEntrega;
    private Integer total;
    private List<DetallePedidoResponse> detalles;
}
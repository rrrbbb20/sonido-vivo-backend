package com.example.sonido_vivo_pedido.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EstadoPedidoRequest {

    @NotBlank(message = "El estado es obligatorio")
    @Pattern(
            regexp = "EN_CAMINO|ENTREGADO",
            message = "El estado debe ser EN_CAMINO o ENTREGADO"
    )
    private String estado;
}
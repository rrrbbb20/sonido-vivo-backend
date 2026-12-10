package com.example.sonido_vivo_pedido.controller;

import com.example.sonido_vivo_pedido.dto.EstadoPedidoRequest;
import com.example.sonido_vivo_pedido.dto.PedidoRequest;
import com.example.sonido_vivo_pedido.dto.PedidoResponse;
import com.example.sonido_vivo_pedido.service.PedidoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @GetMapping
    public List<PedidoResponse> listar() {
        return service.listar();
    }

    @GetMapping("/mis-pedidos")
    public List<PedidoResponse> listarMisPedidos(
            @RequestHeader("Authorization") String authorizationHeader,
            Authentication authentication) {

        if (authentication == null
                || !(authentication.getDetails() instanceof Long usuarioId)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar al usuario del token"
            );
        }

        return service.listarPorUsuario(
                usuarioId,
                authorizationHeader
        );
    }

    @GetMapping("/{id}")
    public PedidoResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<PedidoResponse> crear(
            @Valid @RequestBody PedidoRequest request,
            @RequestHeader("Authorization") String authorizationHeader,
            Authentication authentication) {

        if (authentication == null
                || !(authentication.getDetails() instanceof Long usuarioId)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar al usuario del token"
            );
        }

        PedidoResponse pedidoCreado = service.crear(
                request,
                authorizationHeader,
                usuarioId
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(pedidoCreado);
    }

    @PutMapping("/{id}/estado")
    public PedidoResponse actualizarEstado(
            @PathVariable Long id,
            @Valid @RequestBody EstadoPedidoRequest request) {

        return service.actualizarEstado(id, request.getEstado());
    }
}
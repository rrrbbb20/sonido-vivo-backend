package com.example.sonido_vivo_pedido.service;

import com.example.sonido_vivo_pedido.client.ClienteClient;
import com.example.sonido_vivo_pedido.client.ProductoClient;
import com.example.sonido_vivo_pedido.dto.ClienteInfo;
import com.example.sonido_vivo_pedido.dto.DetallePedidoRequest;
import com.example.sonido_vivo_pedido.dto.DetallePedidoResponse;
import com.example.sonido_vivo_pedido.dto.PedidoRequest;
import com.example.sonido_vivo_pedido.dto.PedidoResponse;
import com.example.sonido_vivo_pedido.dto.ProductoInfo;
import com.example.sonido_vivo_pedido.exception.RecursoNoEncontradoException;
import com.example.sonido_vivo_pedido.model.DetallePedido;
import com.example.sonido_vivo_pedido.model.Pedido;
import com.example.sonido_vivo_pedido.repository.DetallePedidoRepository;
import com.example.sonido_vivo_pedido.repository.PedidoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final ProductoClient productoClient;
    private final ClienteClient clienteClient;

    public PedidoService(
            PedidoRepository pedidoRepository,
            DetallePedidoRepository detallePedidoRepository,
            ProductoClient productoClient,
            ClienteClient clienteClient) {
        this.pedidoRepository = pedidoRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.productoClient = productoClient;
        this.clienteClient = clienteClient;
    }

    public List<PedidoResponse> listar() {
        return pedidoRepository.findAll()
                .stream()
                .map(this::convertirRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarPorUsuario(
            Long usuarioId,
            String authorizationHeader) {

        if (usuarioId == null || usuarioId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar al usuario autenticado"
            );
        }

        ClienteInfo cliente = clienteClient.buscarPorUsuarioId(
                usuarioId,
                authorizationHeader
        );

        if (cliente.getId() == null
                || !usuarioId.equals(cliente.getUsuarioId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo validar el perfil del cliente"
            );
        }

        return pedidoRepository
                .findByClienteIdOrderByFechaPedidoDesc(cliente.getId())
                .stream()
                .map(this::convertirRespuesta)
                .toList();
    }

    public PedidoResponse buscarPorId(Long id) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Pedido no encontrado: " + id
                        )
                );

        return convertirRespuesta(pedido);
    }

    @Transactional
    public PedidoResponse crear(
            PedidoRequest request,
            String authorizationHeader,
            Long usuarioId) {

        String tipoEntrega = request.getTipoEntrega().trim();

        if (!"DESPACHO".equalsIgnoreCase(tipoEntrega)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El tipo de entrega debe ser DESPACHO"
            );
        }

        if (usuarioId == null || usuarioId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar al usuario autenticado"
            );
        }

        ClienteInfo cliente = clienteClient.buscarPorUsuarioId(
                usuarioId,
                authorizationHeader
        );

        if (cliente.getId() == null
                || !usuarioId.equals(cliente.getUsuarioId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo validar el perfil del cliente"
            );
        }

        if (!cliente.getId().equals(request.getClienteId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El pedido no corresponde al cliente autenticado"
            );
        }

        if (request.getDireccionEntrega() == null
                || request.getDireccionEntrega().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La dirección es obligatoria para pedidos con despacho"
            );
        }

        List<DetallePedido> detalles = new ArrayList<>();
        Set<Long> productosIncluidos = new HashSet<>();
        int total = 0;

        for (DetallePedidoRequest detalleRequest : request.getDetalles()) {
            Long productoId = detalleRequest.getProductoId();

            if (!productosIncluidos.add(productoId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "No repitas el mismo producto en el pedido"
                );
            }

            ProductoInfo producto = productoClient.buscarPorId(productoId);

            if (producto.getStock() == null
                    || producto.getStock() < detalleRequest.getCantidad()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Stock insuficiente para el producto: " + productoId
                );
            }

            if (producto.getPrecio() == null || producto.getPrecio() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "El producto no tiene un precio válido"
                );
            }

            int subtotal = producto.getPrecio() * detalleRequest.getCantidad();
            total += subtotal;

            DetallePedido detalle = new DetallePedido();
            detalle.setProductoId(productoId);
            detalle.setCantidad(detalleRequest.getCantidad());
            detalle.setPrecioUnitario(producto.getPrecio());

            detalles.add(detalle);
        }

        for (DetallePedido detalle : detalles) {
            productoClient.descontarStock(
                    detalle.getProductoId(),
                    detalle.getCantidad(),
                    authorizationHeader
            );
        }

        Pedido pedido = new Pedido();
        pedido.setClienteId(cliente.getId());
        pedido.setEstado("EN_PREPARACION");
        pedido.setTipoEntrega(tipoEntrega);
        pedido.setDireccionEntrega(request.getDireccionEntrega().trim());
        pedido.setTotal(total);

        Pedido pedidoGuardado = pedidoRepository.save(pedido);

        for (DetallePedido detalle : detalles) {
            detalle.setPedido(pedidoGuardado);
            detallePedidoRepository.save(detalle);
        }

        return convertirRespuesta(pedidoGuardado);
    }

    @Transactional
    public PedidoResponse actualizarEstado(Long id, String nuevoEstado) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException(
                                "Pedido no encontrado: " + id
                        )
                );

        if (!"DESPACHO".equalsIgnoreCase(pedido.getTipoEntrega())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La actualización de estado solo está habilitada para pedidos con despacho"
            );
        }

        String estadoActual = pedido.getEstado();

        boolean transicionValida =
                ("EN_PREPARACION".equals(estadoActual)
                        && "EN_CAMINO".equals(nuevoEstado))
                || ("EN_CAMINO".equals(estadoActual)
                        && "ENTREGADO".equals(nuevoEstado));

        if (!transicionValida) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transición de estado no permitida: "
                            + estadoActual + " a " + nuevoEstado
            );
        }

        pedido.setEstado(nuevoEstado);

        Pedido pedidoActualizado = pedidoRepository.save(pedido);
        return convertirRespuesta(pedidoActualizado);
    }

    private PedidoResponse convertirRespuesta(Pedido pedido) {
        List<DetallePedidoResponse> detalles =
                detallePedidoRepository.findByPedidoId(pedido.getId())
                        .stream()
                        .map(detalle -> new DetallePedidoResponse(
                                detalle.getId(),
                                detalle.getProductoId(),
                                detalle.getCantidad(),
                                detalle.getPrecioUnitario(),
                                detalle.getPrecioUnitario()
                                        * detalle.getCantidad()
                        ))
                        .toList();

        return new PedidoResponse(
                pedido.getId(),
                pedido.getClienteId(),
                pedido.getFechaPedido(),
                pedido.getEstado(),
                pedido.getTipoEntrega(),
                pedido.getDireccionEntrega(),
                pedido.getTotal(),
                detalles
        );
    }
}
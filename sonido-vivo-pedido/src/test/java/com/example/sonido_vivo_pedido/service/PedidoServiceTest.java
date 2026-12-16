package com.example.sonido_vivo_pedido.service;

import com.example.sonido_vivo_pedido.client.ClienteClient;
import com.example.sonido_vivo_pedido.client.ProductoClient;
import com.example.sonido_vivo_pedido.dto.ClienteInfo;
import com.example.sonido_vivo_pedido.dto.DetallePedidoRequest;
import com.example.sonido_vivo_pedido.dto.PedidoRequest;
import com.example.sonido_vivo_pedido.dto.PedidoResponse;
import com.example.sonido_vivo_pedido.dto.ProductoInfo;
import com.example.sonido_vivo_pedido.exception.RecursoNoEncontradoException;
import com.example.sonido_vivo_pedido.model.DetallePedido;
import com.example.sonido_vivo_pedido.model.Pedido;
import com.example.sonido_vivo_pedido.repository.DetallePedidoRepository;
import com.example.sonido_vivo_pedido.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock private PedidoRepository pedidoRepository;
    @Mock private DetallePedidoRepository detallePedidoRepository;
    @Mock private ProductoClient productoClient;
    @Mock private ClienteClient clienteClient;

    private PedidoService service;
    private final String authorization = "Bearer token-prueba";

    @BeforeEach
    void preparar() {
        service = new PedidoService(
                pedidoRepository, detallePedidoRepository,
                productoClient, clienteClient
        );
    }

    private PedidoRequest solicitud(Long clienteId) {
        return new PedidoRequest(clienteId, "DESPACHO", "Calle 123",
                List.of(new DetallePedidoRequest(10L, 2)));
    }

    private ProductoInfo producto(int stock) {
        ProductoInfo producto = new ProductoInfo();
        producto.setId(10L);
        producto.setPrecio(15000);
        producto.setStock(stock);
        return producto;
    }

    @Test
    void creaPedidoYDescuentaStock() {
        when(clienteClient.buscarPorUsuarioId(5L, authorization))
                .thenReturn(new ClienteInfo(3L, 5L));
        when(productoClient.buscarPorId(10L)).thenReturn(producto(5));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocacion -> {
            Pedido pedido = invocacion.getArgument(0);
            pedido.setId(1L);
            return pedido;
        });

        List<DetallePedido> detalles = new ArrayList<>();
        when(detallePedidoRepository.save(any(DetallePedido.class)))
                .thenAnswer(invocacion -> {
                    DetallePedido detalle = invocacion.getArgument(0);
                    detalle.setId(1L);
                    detalles.add(detalle);
                    return detalle;
                });
        when(detallePedidoRepository.findByPedidoId(1L)).thenReturn(detalles);

        PedidoResponse respuesta = service.crear(solicitud(3L), authorization, 5L);

        assertEquals(1L, respuesta.getId());
        assertEquals("EN_PREPARACION", respuesta.getEstado());
        assertEquals(30000, respuesta.getTotal());
        assertEquals(1, respuesta.getDetalles().size());
        assertEquals(30000, respuesta.getDetalles().get(0).getSubtotal());
        verify(productoClient).descontarStock(10L, 2, authorization);
        verify(pedidoRepository).save(any(Pedido.class));
        verify(detallePedidoRepository).save(any(DetallePedido.class));
    }

    @Test
    void rechazaStockInsuficiente() {
        when(clienteClient.buscarPorUsuarioId(5L, authorization))
                .thenReturn(new ClienteInfo(3L, 5L));
        when(productoClient.buscarPorId(10L)).thenReturn(producto(1));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.crear(solicitud(3L), authorization, 5L));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(productoClient, never()).descontarStock(any(), any(), any());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void rechazaPedidoDeOtroCliente() {
        when(clienteClient.buscarPorUsuarioId(5L, authorization))
                .thenReturn(new ClienteInfo(3L, 5L));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.crear(solicitud(99L), authorization, 5L));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(productoClient, pedidoRepository);
    }

    @Test
    void permitePasarDePreparacionACamino() {
        Pedido pedido = new Pedido();
        pedido.setId(1L);
        pedido.setTipoEntrega("DESPACHO");
        pedido.setEstado("EN_PREPARACION");
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);
        when(detallePedidoRepository.findByPedidoId(1L)).thenReturn(List.of());

        PedidoResponse respuesta = service.actualizarEstado(1L, "EN_CAMINO");

        assertEquals("EN_CAMINO", respuesta.getEstado());
        verify(pedidoRepository).save(pedido);
    }

    @Test
    void rechazaSaltoDirectoAEntregado() {
        Pedido pedido = new Pedido();
        pedido.setId(1L);
        pedido.setTipoEntrega("DESPACHO");
        pedido.setEstado("EN_PREPARACION");
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.actualizarEstado(1L, "ENTREGADO"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void informaCuandoNoExisteElPedido() {
        when(pedidoRepository.findById(9999L)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class,
                () -> service.buscarPorId(9999L));
        verifyNoInteractions(detallePedidoRepository);
    }
}

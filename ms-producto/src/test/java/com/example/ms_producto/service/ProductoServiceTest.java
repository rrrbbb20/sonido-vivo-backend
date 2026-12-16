package com.example.ms_producto.service;

import com.example.ms_producto.dto.ProductoRequest;
import com.example.ms_producto.dto.ProductoResponse;
import com.example.ms_producto.exception.RecursoNoEncontradoException;
import com.example.ms_producto.model.Producto;
import com.example.ms_producto.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock private ProductoRepository repository;
    private ProductoService service;

    @BeforeEach
    void preparar() {
        service = new ProductoService(repository);
    }

    @Test
    void registraProducto() {
        ProductoRequest request = new ProductoRequest();
        request.setNombre("Guitarra");
        request.setCategoria("Guitarras");
        request.setMarca("Marca");
        request.setModelo("Modelo");
        request.setPrecio(15000);
        request.setStock(5);

        when(repository.save(any(Producto.class))).thenAnswer(invocacion -> {
            Producto producto = invocacion.getArgument(0);
            producto.setId(1L);
            return producto;
        });

        ProductoResponse respuesta = service.registrar(request);

        assertEquals(1L, respuesta.getId());
        assertEquals("Guitarra", respuesta.getNombre());
        assertEquals(5, respuesta.getStock());
        verify(repository).save(any(Producto.class));
    }

    @Test
    void informaProductoInexistente() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> service.buscarPorId(99L));
    }

    @Test
    void actualizaProductoExistente() {
        Producto producto = new Producto();
        producto.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(producto));
        when(repository.save(producto)).thenReturn(producto);
        ProductoRequest request = new ProductoRequest();
        request.setNombre("Guitarra actualizada");
        request.setPrecio(20000);
        request.setStock(3);

        ProductoResponse respuesta = service.actualizar(1L, request);

        assertEquals("Guitarra actualizada", respuesta.getNombre());
        assertEquals(20000, respuesta.getPrecio());
        verify(repository).save(producto);
    }

    @Test
    void eliminaProductoExistente() {
        Producto producto = new Producto();
        producto.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(producto));

        service.eliminar(1L);

        verify(repository).delete(producto);
    }

    @Test
    void descuentaStockValido() {
        when(repository.restarStock(1L, 2)).thenReturn(1);
        service.restarStock(1L, 2);
        verify(repository).restarStock(1L, 2);
    }

    @Test
    void rechazaStockInsuficiente() {
        when(repository.restarStock(1L, 9)).thenReturn(0);
        assertThrows(IllegalStateException.class, () -> service.restarStock(1L, 9));
    }

    @Test
    void rechazaCantidadInvalida() {
        assertThrows(IllegalArgumentException.class, () -> service.restarStock(1L, 0));
        verifyNoInteractions(repository);
    }
}

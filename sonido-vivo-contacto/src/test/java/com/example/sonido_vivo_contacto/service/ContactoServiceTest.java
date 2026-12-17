package com.example.sonido_vivo_contacto.service;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.sonido_vivo_contacto.dto.ContactoRequest;
import com.example.sonido_vivo_contacto.dto.ContactoResponse;
import com.example.sonido_vivo_contacto.exception.RecursoNoEncontradoException;
import com.example.sonido_vivo_contacto.model.Contacto;
import com.example.sonido_vivo_contacto.repository.ContactoRepository;

@ExtendWith(MockitoExtension.class)
class ContactoServiceTest {

    @Mock private ContactoRepository repository;
    private ContactoService service;

    @BeforeEach
    void preparar() {
        service = new ContactoService(repository);
    }

    @Test
    void creaMensajeSinEspaciosExternos() {
        when(repository.save(any(Contacto.class))).thenAnswer(invocacion -> {
            Contacto contacto = invocacion.getArgument(0);
            contacto.setId(1L);
            return contacto;
        });

        ContactoResponse respuesta = service.crear(
                new ContactoRequest(" Ana ", " ana@example.com ", " Hola "));

        assertEquals(1L, respuesta.id());
        assertEquals("Ana", respuesta.nombre());
        assertEquals("ana@example.com", respuesta.correo());
        assertEquals("Hola", respuesta.mensaje());
        verify(repository).save(any(Contacto.class));
    }

    @Test
    void listaMensajesOrdenadosPorFecha() {
        Contacto primero = new Contacto();
        primero.setId(2L);
        primero.setNombre("Carlos");
        primero.setCorreo("carlos@example.com");
        primero.setMensaje("Consulta reciente");
        primero.setLeido(false);

        Contacto segundo = new Contacto();
        segundo.setId(1L);
        segundo.setNombre("Ana");
        segundo.setCorreo("ana@example.com");
        segundo.setMensaje("Consulta anterior");
        segundo.setLeido(true);

        when(repository.findAllByOrderByFechaCreacionDesc()).thenReturn(List.of(primero, segundo));

        List<ContactoResponse> respuesta = service.listar();

        assertEquals(2, respuesta.size());
        assertEquals(2L, respuesta.get(0).id());
        assertEquals("Carlos", respuesta.get(0).nombre());
        assertFalse(respuesta.get(0).leido());
        assertEquals(1L, respuesta.get(1).id());
        assertEquals("Ana", respuesta.get(1).nombre());
        assertTrue(respuesta.get(1).leido());
        verify(repository).findAllByOrderByFechaCreacionDesc();
    }

    @Test
    void devuelveListaVaciaCuandoNoHayMensajes() {
        when(repository.findAllByOrderByFechaCreacionDesc()).thenReturn(List.of());

        List<ContactoResponse> respuesta = service.listar();

        assertTrue(respuesta.isEmpty());
        verify(repository).findAllByOrderByFechaCreacionDesc();
    }

    @Test
    void marcaMensajeComoLeido() {
        Contacto contacto = new Contacto();
        contacto.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(contacto));
        when(repository.save(contacto)).thenReturn(contacto);

        ContactoResponse respuesta = service.marcarComoLeido(1L);

        assertTrue(contacto.isLeido());
        assertEquals(1L, respuesta.id());
        assertTrue(respuesta.leido());
        verify(repository).save(contacto);
    }

    @Test
    void rechazaMarcarComoLeidoMensajeInexistente() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.marcarComoLeido(99L));
        verify(repository, never()).save(any());
    }

    @Test
    void eliminaMensajeExistente() {
        Contacto contacto = new Contacto();
        contacto.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(contacto));

        service.eliminar(1L);

        verify(repository).delete(contacto);
    }

    @Test
    void rechazaEliminarMensajeInexistente() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminar(99L));
        verify(repository, never()).delete(any());
    }
}

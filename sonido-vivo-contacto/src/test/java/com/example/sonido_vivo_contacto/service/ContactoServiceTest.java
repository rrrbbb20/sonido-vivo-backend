package com.example.sonido_vivo_contacto.service;

import com.example.sonido_vivo_contacto.dto.ContactoRequest;
import com.example.sonido_vivo_contacto.dto.ContactoResponse;
import com.example.sonido_vivo_contacto.exception.RecursoNoEncontradoException;
import com.example.sonido_vivo_contacto.model.Contacto;
import com.example.sonido_vivo_contacto.repository.ContactoRepository;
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
    void marcaMensajeComoLeido() {
        Contacto contacto = new Contacto();
        contacto.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(contacto));
        when(repository.save(contacto)).thenReturn(contacto);

        service.marcarComoLeido(1L);

        assertTrue(contacto.isLeido());
        verify(repository).save(contacto);
    }

    @Test
    void rechazaEliminarMensajeInexistente() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminar(99L));
        verify(repository, never()).delete(any());
    }
}

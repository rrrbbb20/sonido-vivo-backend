package com.example.sonido_vivo_cliente.service;

import com.example.sonido_vivo_cliente.client.AuthClient;
import com.example.sonido_vivo_cliente.dto.ActualizarClienteRequest;
import com.example.sonido_vivo_cliente.dto.AuthRegistroResponse;
import com.example.sonido_vivo_cliente.dto.ClienteRegistroRequest;
import com.example.sonido_vivo_cliente.dto.ClienteRegistroResponse;
import com.example.sonido_vivo_cliente.model.Cliente;
import com.example.sonido_vivo_cliente.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock private ClienteRepository repository;
    @Mock private AuthClient authClient;
    private ClienteService service;

    @BeforeEach
    void preparar() {
        service = new ClienteService(repository, authClient);
    }

    private ClienteRegistroRequest solicitud() {
        ClienteRegistroRequest request = new ClienteRegistroRequest();
        request.setNombre(" Ana ");
        request.setApellido(" Soto ");
        request.setRut("12345678-5");
        request.setTelefono("912345678");
        request.setCorreo(" ANA@example.com ");
        request.setPassword("Clave123");
        return request;
    }

    @Test
    void registraClienteConUsuarioDeAuth() {
        when(repository.existsByRutIgnoreCase("12345678-5")).thenReturn(false);
        when(authClient.registrarUsuario("ana@example.com", "Clave123"))
                .thenReturn(new AuthRegistroResponse(5L, "token-prueba", "ana@example.com", "CLIENTE"));
        when(repository.save(any(Cliente.class))).thenAnswer(invocacion -> {
            Cliente cliente = invocacion.getArgument(0);
            cliente.setId(3L);
            return cliente;
        });

        ClienteRegistroResponse respuesta = service.registrar(solicitud());

        assertEquals(3L, respuesta.getId());
        assertEquals(5L, respuesta.getUsuarioId());
        assertEquals("Ana", respuesta.getNombre());
        verify(repository).save(argThat(c -> Long.valueOf(5L).equals(c.getUsuarioId())));
    }

    @Test
    void rechazaRutDuplicadoSinLlamarAuth() {
        when(repository.existsByRutIgnoreCase("12345678-5")).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.registrar(solicitud()));
        verifyNoInteractions(authClient);
        verify(repository, never()).save(any());
    }

    @Test
    void impideModificarPerfilAjeno() {
        Cliente cliente = new Cliente();
        cliente.setId(3L);
        cliente.setUsuarioId(5L);
        when(repository.findById(3L)).thenReturn(Optional.of(cliente));
        var auth = new UsernamePasswordAuthenticationToken("otro", null,
                List.of(new SimpleGrantedAuthority("ROLE_CLIENTE")));
        auth.setDetails(8L);

        assertThrows(AccessDeniedException.class,
                () -> service.actualizar(3L, new ActualizarClienteRequest(), auth));
        verify(repository, never()).save(any());
    }
}

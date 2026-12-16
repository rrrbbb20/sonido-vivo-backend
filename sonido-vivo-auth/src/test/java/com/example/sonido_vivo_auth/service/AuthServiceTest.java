package com.example.sonido_vivo_auth.service;

import com.example.sonido_vivo_auth.dto.LoginRequest;
import com.example.sonido_vivo_auth.dto.LoginResponse;
import com.example.sonido_vivo_auth.dto.RegistroRequest;
import com.example.sonido_vivo_auth.model.Rol;
import com.example.sonido_vivo_auth.model.Usuario;
import com.example.sonido_vivo_auth.repository.UsuarioRepository;
import com.example.sonido_vivo_auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UsuarioRepository repository;
    @Mock private PasswordEncoder encoder;
    @Mock private JwtService jwt;
    private AuthService service;

    @BeforeEach
    void preparar() {
        service = new AuthService(repository, encoder, jwt);
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setCorreo("cliente@example.com");
        usuario.setContrasena("hash");
        usuario.setRol(Rol.CLIENTE);
        return usuario;
    }

    @Test
    void iniciaSesionConCredencialesValidas() {
        Usuario usuario = usuario();
        when(repository.findByCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));
        when(encoder.matches("Clave123", "hash")).thenReturn(true);
        when(jwt.generar(usuario)).thenReturn("token-prueba");

        LoginResponse respuesta = service.login(new LoginRequest(usuario.getCorreo(), "Clave123"));

        assertEquals(1L, respuesta.idUsuario());
        assertEquals("token-prueba", respuesta.token());
        assertEquals("CLIENTE", respuesta.rol());
    }

    @Test
    void rechazaContrasenaIncorrecta() {
        Usuario usuario = usuario();
        when(repository.findByCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));
        when(encoder.matches("incorrecta", "hash")).thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> service.login(new LoginRequest(usuario.getCorreo(), "incorrecta")));
        verifyNoInteractions(jwt);
    }

    @Test
    void rechazaCorreoDuplicado() {
        when(repository.existsByCorreo("cliente@example.com")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.registrarCliente(new RegistroRequest("cliente@example.com", "Clave123")));
        verify(repository, never()).save(any());
        verifyNoInteractions(encoder, jwt);
    }

    @Test
    void registraClienteConRolYContrasenaCodificada() {
        Usuario guardado = usuario();
        when(repository.existsByCorreo(guardado.getCorreo())).thenReturn(false);
        when(encoder.encode("Clave123")).thenReturn("hash");
        when(repository.save(any(Usuario.class))).thenReturn(guardado);
        when(jwt.generar(guardado)).thenReturn("token-prueba");

        LoginResponse respuesta = service.registrarCliente(
                new RegistroRequest(guardado.getCorreo(), "Clave123"));

        assertEquals("CLIENTE", respuesta.rol());
        assertEquals("token-prueba", respuesta.token());
        verify(repository).save(argThat(u -> u.getRol() == Rol.CLIENTE
                && "hash".equals(u.getContrasena())));
    }
}

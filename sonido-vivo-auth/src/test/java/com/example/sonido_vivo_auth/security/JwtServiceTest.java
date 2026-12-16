package com.example.sonido_vivo_auth.security;

import com.example.sonido_vivo_auth.model.Rol;
import com.example.sonido_vivo_auth.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService servicio(String clave, long duracion) {
        JwtService service = new JwtService();
        String secreto = Base64.getEncoder().encodeToString(clave.getBytes(StandardCharsets.UTF_8));
        ReflectionTestUtils.setField(service, "secret", secreto);
        ReflectionTestUtils.setField(service, "issuer", "sonido-vivo-auth");
        ReflectionTestUtils.setField(service, "expirationMs", duracion);
        return service;
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setId(5L);
        usuario.setCorreo("cliente@example.com");
        usuario.setRol(Rol.CLIENTE);
        return usuario;
    }

    @Test
    void generaYValidaTokenConRol() {
        JwtService service = servicio("clave-de-prueba-de-32-bytes-00001", 3600000);
        String token = service.generar(usuario());

        Claims claims = service.validar(token);

        assertEquals("cliente@example.com", claims.getSubject());
        assertEquals("CLIENTE", claims.get("rol", String.class));
        assertEquals(5L, ((Number) claims.get("idUsuario")).longValue());
        assertEquals("sonido-vivo-auth", claims.getIssuer());
    }

    @Test
    void rechazaTokenFirmadoConOtraClave() {
        JwtService emisor = servicio("clave-de-prueba-de-32-bytes-00001", 3600000);
        JwtService otro = servicio("otra-clave-de-prueba-32-bytes-002", 3600000);
        String token = emisor.generar(usuario());

        assertThrows(JwtException.class, () -> otro.validar(token));
    }

    @Test
    void rechazaTokenVencido() {
        JwtService service = servicio("clave-de-prueba-de-32-bytes-00001", -60000);
        String token = service.generar(usuario());

        assertThrows(JwtException.class, () -> service.validar(token));
    }
}

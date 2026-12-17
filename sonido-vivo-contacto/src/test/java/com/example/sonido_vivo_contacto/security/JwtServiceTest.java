package com.example.sonido_vivo_contacto.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.IncorrectClaimException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;

class JwtServiceTest {

    private static final String ISSUER = "sonido-vivo-auth";
    private static final String SECRET_BASE64 = Base64.getEncoder()
            .encodeToString("clave-secreta-de-pruebas-jwt-sonido-vivo-2026".getBytes(StandardCharsets.UTF_8));
    private static final String OTRA_SECRET_BASE64 = Base64.getEncoder()
            .encodeToString("otra-clave-secreta-distinta-para-pruebas-2026".getBytes(StandardCharsets.UTF_8));

    private JwtService jwtService;

    @BeforeEach
    void preparar() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", SECRET_BASE64);
        ReflectionTestUtils.setField(jwtService, "issuer", ISSUER);
    }

    private String generarToken(String secretBase64, String issuer, Instant expiracion) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretBase64));
        return Jwts.builder()
                .subject("admin@sonidovivo.cl")
                .issuer(issuer)
                .claim("rol", "ADMINISTRADOR")
                .issuedAt(Date.from(Instant.now().minusSeconds(3600)))
                .expiration(Date.from(expiracion))
                .signWith(key)
                .compact();
    }

    @Test
    void validaTokenCorrectoYExtraeClaims() {
        String token = generarToken(SECRET_BASE64, ISSUER, Instant.now().plusSeconds(3600));

        Claims claims = jwtService.validar(token);

        assertEquals("admin@sonidovivo.cl", claims.getSubject());
        assertEquals(ISSUER, claims.getIssuer());
        assertEquals("ADMINISTRADOR", claims.get("rol", String.class));
    }

    @Test
    void rechazaTokenExpirado() {
        String token = generarToken(SECRET_BASE64, ISSUER, Instant.now().minusSeconds(60));

        assertThrows(ExpiredJwtException.class, () -> jwtService.validar(token));
    }

    @Test
    void rechazaTokenFirmadoConOtraClave() {
        String token = generarToken(OTRA_SECRET_BASE64, ISSUER, Instant.now().plusSeconds(3600));

        assertThrows(SignatureException.class, () -> jwtService.validar(token));
    }

    @Test
    void rechazaTokenConIssuerIncorrecto() {
        String token = generarToken(SECRET_BASE64, "otro-emisor", Instant.now().plusSeconds(3600));

        assertThrows(IncorrectClaimException.class, () -> jwtService.validar(token));
    }

    @Test
    void rechazaTokenMalformado() {
        assertThrows(MalformedJwtException.class, () -> jwtService.validar("token.invalido.aqui"));
    }
}
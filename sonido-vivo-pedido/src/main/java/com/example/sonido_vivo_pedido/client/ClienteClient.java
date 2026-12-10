package com.example.sonido_vivo_pedido.client;

import com.example.sonido_vivo_pedido.dto.ClienteApiResponse;
import com.example.sonido_vivo_pedido.dto.ClienteInfo;
import com.example.sonido_vivo_pedido.exception.RecursoNoEncontradoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Component
public class ClienteClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${app.clientes.url}")
    private String clientesUrl;

    public ClienteInfo buscarPorUsuarioId(
            Long usuarioId,
            String authorizationHeader
    ) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);

        HttpEntity<Void> solicitud = new HttpEntity<>(headers);

        try {
            ClienteApiResponse respuesta = restTemplate.exchange(
                    clientesUrl + "/usuario/" + usuarioId,
                    HttpMethod.GET,
                    solicitud,
                    ClienteApiResponse.class
            ).getBody();

            if (respuesta == null
                    || !respuesta.isSuccess()
                    || respuesta.getData() == null) {
                throw new IllegalStateException(
                        "El microservicio de clientes devolvió una respuesta inválida"
                );
            }

            return respuesta.getData();

        } catch (HttpClientErrorException.NotFound ex) {
            throw new RecursoNoEncontradoException(
                    "No existe un perfil de cliente para el usuario: " + usuarioId
            );
        }
    }
}
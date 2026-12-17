package com.bootcamp.usuarios.util;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.bootcamp.usuarios.model.Estado;
import com.bootcamp.usuarios.model.Mensaje;
import com.bootcamp.usuarios.model.Usuario;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Optional;

public final class Http {
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private Http() {
    }

    public static APIGatewayV2HTTPResponse responder(Estado estado, Object cuerpo) {
        try {
            return APIGatewayV2HTTPResponse.builder()
                    .withStatusCode(estado.getCodigo())
                    .withHeaders(Map.of("Content-Type", "application/json"))
                    .withBody(MAPPER.writeValueAsString(cuerpo))
                    .build();
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static APIGatewayV2HTTPResponse responder(Estado estado, Mensaje mensaje) {
        return responder(estado, Map.of("message", mensaje.getTexto()));
    }

    // Vacio si no llego body o no es un JSON valido
    public static Optional<Usuario> leerUsuario(APIGatewayV2HTTPEvent event) {
        if (event.getBody() == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(MAPPER.readValue(event.getBody(), Usuario.class));
        } catch (JsonProcessingException e) {
            return Optional.empty();
        }
    }

    public static boolean tieneTexto(String valor) {
        return valor != null && !valor.isBlank();
    }
}

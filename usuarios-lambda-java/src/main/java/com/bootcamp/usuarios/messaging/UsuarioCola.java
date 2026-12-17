package com.bootcamp.usuarios.messaging;

import com.bootcamp.usuarios.model.Usuario;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.io.UncheckedIOException;

public final class UsuarioCola {
    private static final SqsClient CLIENTE = SqsClient.builder()
            .httpClientBuilder(UrlConnectionHttpClient.builder())
            .build();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private UsuarioCola() {
    }

    public static void encolar(Usuario usuario) {
        String cuerpo;
        try {
            cuerpo = MAPPER.writeValueAsString(usuario);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
        }
        CLIENTE.sendMessage(request -> request
                .queueUrl(System.getenv("COLA_URL"))
                .messageBody(cuerpo));
    }
}

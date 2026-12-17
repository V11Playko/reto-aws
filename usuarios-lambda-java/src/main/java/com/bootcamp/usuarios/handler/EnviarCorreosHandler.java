package com.bootcamp.usuarios.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.bootcamp.usuarios.model.Usuario;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.sns.SnsClient;

import java.io.UncheckedIOException;

// La dispara SQS, cada record es un mensaje de la cola
public class EnviarCorreosHandler implements RequestHandler<SQSEvent, Void> {
    private static final SnsClient CLIENTE = SnsClient.builder()
            .httpClientBuilder(UrlConnectionHttpClient.builder())
            .build();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private enum Correo {
        ASUNTO("Nuevo usuario creado (Java)"),
        CUERPO("Se creo un usuario%n%nid: %s%nnombre: %s%nemail: %s");

        private final String texto;

        Correo(String texto) {
            this.texto = texto;
        }
    }

    @Override
    public Void handleRequest(SQSEvent event, Context context) {
        for (SQSEvent.SQSMessage record : event.getRecords()) {
            Usuario usuario = leer(record.getBody());
            CLIENTE.publish(request -> request
                    .topicArn(System.getenv("TEMA_ARN"))
                    .subject(Correo.ASUNTO.texto)
                    .message(Correo.CUERPO.texto.formatted(
                            usuario.getId(), usuario.getNombre(), usuario.getEmail())));
        }
        return null;
    }

    private Usuario leer(String cuerpo) {
        try {
            return MAPPER.readValue(cuerpo, Usuario.class);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
        }
    }
}

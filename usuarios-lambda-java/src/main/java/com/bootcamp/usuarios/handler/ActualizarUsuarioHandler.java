package com.bootcamp.usuarios.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.bootcamp.usuarios.model.Estado;
import com.bootcamp.usuarios.model.Mensaje;
import com.bootcamp.usuarios.model.Usuario;
import com.bootcamp.usuarios.repository.UsuarioMemoria;
import com.bootcamp.usuarios.util.Http;

public class ActualizarUsuarioHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
        Usuario usuario = Http.leerUsuario(event).orElse(null);
        if (usuario == null) {
            return Http.responder(Estado.PETICION_INVALIDA, Mensaje.CUERPO_INVALIDO);
        }
        if (!Http.tieneTexto(usuario.getNombre()) || !Http.tieneTexto(usuario.getEmail())) {
            return Http.responder(Estado.PETICION_INVALIDA, Mensaje.CAMPOS_OBLIGATORIOS_ACTUALIZAR);
        }
        // El id que manda es el de la ruta
        usuario.setId(event.getPathParameters().get("id"));
        if (!UsuarioMemoria.actualizar(usuario)) {
            return Http.responder(Estado.NO_ENCONTRADO, Mensaje.USUARIO_NO_EXISTE);
        }
        return Http.responder(Estado.OK, usuario);
    }
}

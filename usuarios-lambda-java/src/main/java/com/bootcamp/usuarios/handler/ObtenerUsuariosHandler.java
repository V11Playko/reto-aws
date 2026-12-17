package com.bootcamp.usuarios.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.bootcamp.usuarios.model.Estado;
import com.bootcamp.usuarios.repository.UsuarioMemoria;
import com.bootcamp.usuarios.util.Http;

public class ObtenerUsuariosHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
        return Http.responder(Estado.OK, UsuarioMemoria.listar());
    }
}

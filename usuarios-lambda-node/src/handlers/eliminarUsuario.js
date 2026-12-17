const { eliminar } = require("../dynamo");
const { Estado, Mensaje, responder } = require("../http");

exports.handler = async (event) => {
  if (!(await eliminar(event.pathParameters.id))) {
    return responder(Estado.NO_ENCONTRADO, { message: Mensaje.USUARIO_NO_EXISTE });
  }
  return responder(Estado.OK, { message: Mensaje.USUARIO_ELIMINADO });
};

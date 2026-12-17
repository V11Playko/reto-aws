const { usuarios } = require("../memoria");
const { Estado, Mensaje, responder } = require("../http");

exports.handler = async (event) => {
  if (!usuarios.delete(event.pathParameters.id)) {
    return responder(Estado.NO_ENCONTRADO, { message: Mensaje.USUARIO_NO_EXISTE });
  }
  return responder(Estado.OK, { message: Mensaje.USUARIO_ELIMINADO });
};

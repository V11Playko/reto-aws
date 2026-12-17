const { usuarios } = require("../memoria");
const { Estado, Mensaje, responder, leerCuerpo, tieneTexto } = require("../http");

exports.handler = async (event) => {
  const { id } = event.pathParameters;
  const cuerpo = leerCuerpo(event);
  if (!cuerpo) {
    return responder(Estado.PETICION_INVALIDA, { message: Mensaje.CUERPO_INVALIDO });
  }

  const { nombre, email } = cuerpo;
  if (![nombre, email].every(tieneTexto)) {
    return responder(Estado.PETICION_INVALIDA, { message: Mensaje.CAMPOS_OBLIGATORIOS_ACTUALIZAR });
  }
  if (!usuarios.has(id)) {
    return responder(Estado.NO_ENCONTRADO, { message: Mensaje.USUARIO_NO_EXISTE });
  }

  const usuario = { id, nombre, email };
  usuarios.set(id, usuario);
  return responder(Estado.OK, usuario);
};

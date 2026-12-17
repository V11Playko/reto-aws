const { usuarios } = require("../memoria");
const { Estado, Mensaje, responder, leerCuerpo, tieneTexto } = require("../http");

exports.handler = async (event) => {
  const cuerpo = leerCuerpo(event);
  if (!cuerpo) {
    return responder(Estado.PETICION_INVALIDA, { message: Mensaje.CUERPO_INVALIDO });
  }

  const { id, nombre, email } = cuerpo;
  if (![id, nombre, email].every(tieneTexto)) {
    return responder(Estado.PETICION_INVALIDA, { message: Mensaje.CAMPOS_OBLIGATORIOS_CREAR });
  }
  if (usuarios.has(id)) {
    return responder(Estado.CONFLICTO, { message: Mensaje.USUARIO_EXISTE });
  }

  const usuario = { id, nombre, email };
  usuarios.set(id, usuario);
  return responder(Estado.CREADO, usuario);
};

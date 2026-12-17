const { crear } = require("../dynamo");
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
  const usuario = { id, nombre, email };
  if (!(await crear(usuario))) {
    return responder(Estado.CONFLICTO, { message: Mensaje.USUARIO_EXISTE });
  }

  return responder(Estado.CREADO, usuario);
};

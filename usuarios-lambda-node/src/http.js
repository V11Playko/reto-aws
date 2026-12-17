const Estado = Object.freeze({
  OK: 200,
  CREADO: 201,
  PETICION_INVALIDA: 400,
  NO_ENCONTRADO: 404,
  CONFLICTO: 409,
});

const Mensaje = Object.freeze({
  CUERPO_INVALIDO: "El cuerpo debe ser un JSON valido",
  CAMPOS_OBLIGATORIOS_CREAR: "id, nombre y email son obligatorios",
  CAMPOS_OBLIGATORIOS_ACTUALIZAR: "nombre y email son obligatorios",
  USUARIO_EXISTE: "Ya existe un usuario con ese id",
  USUARIO_NO_EXISTE: "Usuario no encontrado",
  USUARIO_ELIMINADO: "Usuario eliminado",
});

const responder = (estado, cuerpo) => ({
  statusCode: estado,
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify(cuerpo),
});

// Devuelve null si el body no es un objeto JSON
const leerCuerpo = (event) => {
  try {
    const cuerpo = JSON.parse(event.body);
    return cuerpo && typeof cuerpo === "object" && !Array.isArray(cuerpo) ? cuerpo : null;
  } catch {
    return null;
  }
};

const tieneTexto = (valor) => typeof valor === "string" && valor.trim() !== "";

module.exports = { Estado, Mensaje, responder, leerCuerpo, tieneTexto };

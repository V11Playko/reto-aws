// Usuarios en memoria. Cada lambda tiene su propia copia y se pierde cuando AWS la apaga
const usuarios = new Map([
  ["1", { id: "1", nombre: "Ana Gomez", email: "ana@correo.com" }],
  ["2", { id: "2", nombre: "Luis Perez", email: "luis@correo.com" }],
]);

module.exports = { usuarios };

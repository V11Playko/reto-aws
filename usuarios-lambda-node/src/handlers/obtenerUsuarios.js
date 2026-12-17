const { usuarios } = require("../memoria");
const { Estado, responder } = require("../http");

exports.handler = async () => responder(Estado.OK, [...usuarios.values()]);

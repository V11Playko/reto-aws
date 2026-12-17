const { listar } = require("../dynamo");
const { Estado, responder } = require("../http");

exports.handler = async () => responder(Estado.OK, await listar());

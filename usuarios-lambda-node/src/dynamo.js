// El SDK v3 ya viene en el runtime de Node de Lambda, no hay que instalarlo
const { DynamoDBClient } = require("@aws-sdk/client-dynamodb");
const {
  DynamoDBDocumentClient,
  paginateScan,
  PutCommand,
  DeleteCommand,
} = require("@aws-sdk/lib-dynamodb");

const cliente = DynamoDBDocumentClient.from(new DynamoDBClient({}));
const tabla = process.env.TABLA_USUARIOS;

const Condicion = Object.freeze({
  NO_EXISTE: "attribute_not_exists(id)",
  EXISTE: "attribute_exists(id)",
});

// false si no se cumplio la condicion, cualquier otro error sigue su camino
const ejecutar = async (comando) => {
  try {
    await cliente.send(comando);
    return true;
  } catch (error) {
    if (error.name === "ConditionalCheckFailedException") {
      return false;
    }
    throw error;
  }
};

const listar = async () => {
  const usuarios = [];
  for await (const pagina of paginateScan({ client: cliente }, { TableName: tabla })) {
    usuarios.push(...(pagina.Items ?? []));
  }
  return usuarios;
};

// false si ya habia un usuario con ese id
const crear = (usuario) =>
  ejecutar(new PutCommand({ TableName: tabla, Item: usuario, ConditionExpression: Condicion.NO_EXISTE }));

// false si no existe
const actualizar = (usuario) =>
  ejecutar(new PutCommand({ TableName: tabla, Item: usuario, ConditionExpression: Condicion.EXISTE }));

// false si no existe
const eliminar = (id) =>
  ejecutar(new DeleteCommand({ TableName: tabla, Key: { id }, ConditionExpression: Condicion.EXISTE }));

module.exports = { listar, crear, actualizar, eliminar };

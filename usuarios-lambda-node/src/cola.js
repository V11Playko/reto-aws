const { SQSClient, SendMessageCommand } = require("@aws-sdk/client-sqs");

const cliente = new SQSClient({});

const encolar = (usuario) =>
  cliente.send(
    new SendMessageCommand({
      QueueUrl: process.env.COLA_URL,
      MessageBody: JSON.stringify(usuario),
    })
  );

module.exports = { encolar };

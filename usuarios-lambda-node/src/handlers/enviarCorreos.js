const { SNSClient, PublishCommand } = require("@aws-sdk/client-sns");

const cliente = new SNSClient({});

const Correo = Object.freeze({
  ASUNTO: "Nuevo usuario creado (Node)",
});

// La dispara SQS, cada record es un mensaje de la cola
exports.handler = async (event) => {
  for (const record of event.Records) {
    const { id, nombre, email } = JSON.parse(record.body);
    await cliente.send(
      new PublishCommand({
        TopicArn: process.env.TEMA_ARN,
        Subject: Correo.ASUNTO,
        Message: `Se creo un usuario\n\nid: ${id}\nnombre: ${nombre}\nemail: ${email}`,
      })
    );
  }
};

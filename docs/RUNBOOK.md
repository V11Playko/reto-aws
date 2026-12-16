# Runbook reto AWS

Aca voy anotando lo que hice en cada HU, para que no se me olvide cuando tenga que presentar.

## HU02 - Base de datos en RDS

La idea de esta HU era dejar de guardar las personas en el postgres de mi pc y guardarlas en uno que esta en AWS. En el codigo no tuve que cambiar nada porque la conexion ya la leia por variables de entorno.

### Lo que hice

1. Antes de crear nada me puse un budget de 5 dolares en Billing, para que me avise al correo y no llevarme un susto terrible. Y deje la region en us-east-1.

2. Me fui a RDS y cree la base de datos:
   - motor postgres, plantilla free tier
   - le puse `persona-db`
   - la instancia mas pequena (micro), 20 GB y sin autoscaling
   - la clave la maneje yo (self managed), porque si la dejo en secrets manager me cobran
   - public access en yes
   - le cree un security group nuevo, `persona-rds-sg`
   - en additional configuration le puse `persona` como nombre inicial de la bd. Ojo con esto, si no lo pongo no me crea la base

3. Espere a que quedara en Available.

4. Me fui al security group y en las inbound rules abri el puerto 5432 para `0.0.0.0/0`, o sea cualquier ip. Lo hice asi porque la HU pide que se pueda acceder desde cualquier parte del mundo, en un proyecto real no lo dejaria abierto.

5. Me conecte desde IntelliJ y desde DBeaver con el endpoint de la RDS, la base `persona` y el usuario postgres, para revisar que si dejara entrar. No cree ningun esquema, use el `public` que ya trae postgres.

6. En IntelliJ le cambie las variables a la configuracion del bootRun para que apunte a la RDS:

   ```
   DB_URL=jdbc:postgresql://<endpoint de la rds>:5432/persona?sslmode=require
   DB_USERNAME=postgres
   DB_PASSWORD=<mi clave>
   DB_SCHEMA=public
   ```

   El `sslmode=require` es para que la conexion vaya cifrada, ya que va por internet.

7. Levante la api. La tabla `personas` no la cree yo, la crea hibernate cuando arranca.

### Como se que funciona

- Corro la coleccion de postman (guardar y consultar persona).
- Despues en la consola sql corro `SELECT * FROM public.personas;` y ahi tiene que salir la persona que guarde.

### Cosas para acordarme

- Si no me conecta, revisar primero que la RDS este encendida, que public access este en yes y que el security group tenga el 5432 abierto.
- Cuando termino de trabajar le doy Stop temporarily para no gastar. AWS la vuelve a prender sola a los 7 dias.
- Cuando acabe todo el reto tengo que borrar la RDS.

## HU03 - Desplegar la api

Esta es la mas larga, asi que la parti en 3 para no volverme loco: primero docker y ECR, despues ECS con el balanceador y al final el api gateway.

Para no enredarme: la imagen de docker es una caja que trae java y mi jar, me guie de repos anteriores y aplique multi stage, 
ECR es la bodega donde guardo esa caja y ECS es el que la saca de ahi y la prende.

### Parte 1 - Docker y ECR

1. Saque la rama `feature/hu03-desplegar-api`.

2. El Dockerfile esta en `persona-service/deployment/Dockerfile` y tiene dos etapas: en la primera compila el proyecto y en la segunda solo deja java y el jar, asi la imagen no se lleva el codigo ni gradle. Tambien tengo un `.dockerignore` para que no meta carpetas que no necesita.

3. Abri Docker Desktop y construi la imagen, parado en `persona-service`:

   ```powershell
   docker build --platform linux/amd64 --provenance=false -t persona-service -f deployment/Dockerfile .
   ```

4. Antes de subirla la probe en mi pc apuntando a la RDS (con la RDS prendida y la api de intellij apagada, porque usan el mismo puerto):

   ```powershell
   $env:DB_URL = "jdbc:postgresql://<endpoint de la rds>:5432/persona?sslmode=require"
   $env:DB_USERNAME = "postgres"
   $env:DB_PASSWORD = "<mi clave>"
   $env:DB_SCHEMA = "public"
   docker run --rm -p 8080:8080 -e DB_URL -e DB_USERNAME -e DB_PASSWORD -e DB_SCHEMA persona-service
   ```

   Corri postman contra eso para ver que guardara y consultara.

5. Instale el aws cli con `winget install Amazon.AWSCLI`.

6. En IAM cree un usuario `reto-cli`, sin acceso a la consola, con la politica `AmazonEC2ContainerRegistryPowerUser` que es la que deja subir imagenes a ECR. Le saque una access key y la configure en mi pc:

   ```powershell
   aws configure --profile reto
   ```

   Region `us-east-1` y formato `json`.

7. En ECR cree un repositorio privado que se llama `persona-service`.

8. Subi la imagen. Son 3 cosas: loguearme, ponerle a la imagen la direccion de ECR y hacerle push:

   ```powershell
   $ACCOUNT = aws sts get-caller-identity --query Account --output text --profile reto
   $REGISTRY = "$ACCOUNT.dkr.ecr.us-east-1.amazonaws.com"

   aws ecr get-login-password --region us-east-1 --profile reto | docker login --username AWS --password-stdin $REGISTRY
   docker tag persona-service:latest "$REGISTRY/persona-service:latest"
   docker push "$REGISTRY/persona-service:latest"
   ```

9. Me fui a ECR a revisar que saliera la imagen con el tag `latest`.

Si cambio algo del codigo tengo que volver a hacer el build (paso 3) y el push (paso 8), porque lo que esta en ECR es una foto de como estaba la api cuando la construi.

### Parte 2 - ECS y balanceador

Pendienteeee

### Parte 3 - API Gateway

One moment

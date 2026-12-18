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

Lo que queda armado es esto: postman le pega al balanceador por el 80, el balanceador le pasa la peticion al contenedor por el 8080 y el contenedor guarda en la RDS. El balanceador lo necesito porque cada vez que ECS reinicia el contenedor le cambia la ip, y el balanceador si tiene una direccion fija.

Antes de empezar, prender la RDS.

1. Cree dos security groups en la VPC default:
   - `persona-alb-sg`: HTTP 80 desde My IP, por ahora solo yo le pego al balanceador
   - `persona-ecs-sg`: TCP 8080 desde `persona-alb-sg`, asi al contenedor solo le habla el balanceador

2. Cree el target group `persona-tg`: tipo IP addresses (con Fargate tiene que ser ese), HTTP 8080 y health check en `/actuator/health`. No le registre ninguna ip, eso lo hace ECS solito.

3. Cree el balanceador `persona-alb`: application load balancer, internet-facing, zonas `us-east-1a` y `us-east-1b` (con dos alcanza, cada zona que marco es otra ip publica que me cobran), security group `persona-alb-sg` y el listener 80 apuntando a `persona-tg`.

4. En ECS cree el cluster `reto-devops` con Fargate.

5. Cree el task definition `persona-service`, que es como la receta del contenedor:
   - Fargate, Linux/X86_64, 0.5 vCPU y 1 GB
   - role `ecsTaskExecutionRole`
   - imagen: la `persona-service:latest` de ECR, puerto 8080
   - variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` y `DB_SCHEMA` (por ahora van ahi a la vista, eso se arregla en la HU05)

6. En el cluster cree el service `persona-service`, que es el que se encarga de que siempre haya un contenedor prendido:
   - 1 tarea
   - subnets solo las de `us-east-1a` y `us-east-1b`, las mismas del balanceador
   - security group `persona-ecs-sg`
   - public ip en ON, si no no puede bajar la imagen de ECR
   - balanceador existente `persona-alb` con `persona-tg`
   - health check grace period en 120, para darle tiempo a spring de arrancar

7. Espere a que el target saliera healthy. Abri `http://<dns del balanceador>/actuator/health` y me salio UP. Despues en postman cambie el `base_url` a `http://<dns del balanceador>/api/v1` y corri la coleccion.

Si algo falla:
- la tarea no baja la imagen: revisar la public ip
- prende y se muere: mirar los logs de la tarea, casi siempre es una variable mal o la RDS apagada
- el target sale unhealthy: revisar el path del health check, el puerto 8080 y el security group del ecs
- el target sale unused: la tarea cayo en una zona que no marque en el balanceador
- se queda cargando en el navegador: me cambio la ip, volver a poner My IP en `persona-alb-sg`

Para no gastar: service en 0 tareas y detener la RDS. El balanceador cobra aunque no lo use.

### Parte 3 - API Gateway

Al final queda asi: postman -> api gateway -> vpc link -> balanceador interno -> contenedor -> RDS. El vpc link es como un tunel para que el api gateway le pueda hablar al balanceador por dentro de mi red.

1. Cree el security group `persona-vpclink-sg`, sin reglas de entrada y con la de salida que trae por defecto.

2. En `persona-alb-sg` agregue una regla: HTTP 80 desde `persona-vpclink-sg`.

3. En API Gateway cree el VPC link `persona-vpc-link`, con las subnets de `us-east-1a` y `us-east-1b` y el security group `persona-vpclink-sg`. Espere a que dijera Available.

4. Cree una HTTP API (no REST) que se llama `persona-api`, con el stage `$default` y auto deploy.

5. Le cree las dos rutas:
   - `POST /api/v1/personas`
   - `GET /api/v1/personas/{identificacion}`

6. A la ruta del POST le cree una integracion de tipo private resource, apuntando al listener 80 del balanceador por el vpc link. A la del GET le puse esa misma integracion.

7. El invoke url lo encontre en Deploy -> Stages -> `$default`. En postman puse de `base_url` esa url con `/api/v1` al final y corri la coleccion.

### Algo que me paso

El balanceador lo habia creado internet-facing y el api gateway me respondia `503 Service Unavailable`, aunque los security groups, el vpc link y las rutas estaban bien. Lo solucione creandolo de nuevo pero internal:

- borre `persona-alb` (el target group no)
- cree `persona-alb-int`, scheme internal, con las mismas zonas, el mismo `persona-alb-sg` y el mismo `persona-tg`
- edite la integracion en el api gateway para que apuntara al balanceador nuevo
- en `persona-alb-sg` deje solo la regla de `persona-vpclink-sg`, la de My IP ya no sirve

No tuve que tocar ECS ni la imagen. Entonces lo del paso 3 de la parte 2 va internal desde el principio, y la prueba se hace por el api gateway porque al dns del balanceador ya no le puedo pegar desde mi pc.

### Como se que funciona

- La coleccion de postman pasa contra la url del api gateway.
- `SELECT * FROM public.personas;` me muestra lo que guarde.
- Si abro el dns del balanceador en el navegador no carga, o sea que solo se entra por el api gateway.

## HU04 - Autenticacion con Cognito

Hasta aca cualquiera que tuviera la url le podia pegar a la api. La idea de esta HU es que solo entre el que traiga un token valido. 
No tuve que tocar codigo, el token lo revisa el api gateway antes de que la peticion llegue a spring

El flujo es como el de iniciar sesion con google que hice hace tiempo:

1. postman me abre el login de cognito
2. pongo mi correo y mi clave
3. cognito me devuelve al callback de postman con un code temporal
4. postman cambia ese code + el client id + el client secret por un access token
5. le pego a la api con `Authorization: Bearer <token>`
6. el api gateway revisa el token, si esta bien pasa y si no me responde 401

### Parte 1 - Cognito y sacar el token

Para esta parte no hay que prender nada.

1. En Cognito (us-east-1) cree un user pool:
   - tipo traditional web application, que es la que trae client secret. **La de machine to machine no**, esa es cara
   - de nombre `persona-postman`
   - inicio de sesion con email y sin self registration
   - return url: `https://oauth.pstmn.io/v1/callback`

2. En el app client, en login pages, revise que estuviera:
   - ese mismo callback
   - solo authorization code grant
   - scopes `openid` y `email`

3. En Users cree mi usuario con el correo verificado y una clave temporal. La clave me la hace cambiar en el primer login.

4. Anote 4 datos: el user pool id (overview), el client id y el client secret (app clients) y el domain (branding -> domain). El client secret no va en el repo.

5. En postman, en Authorization -> OAuth 2.0, lo configure asi:
   - grant type: authorization code
   - callback url: `https://oauth.pstmn.io/v1/callback`, con authorize using browser marcado
   - auth url: `<domain>/oauth2/authorize`
   - access token url: `<domain>/oauth2/token`
   - client id y client secret: los de cognito
   - scope: `openid email`
   - client authentication: send as basic auth header

   Le di Get New Access Token, inicie sesion en el navegador y me devolvio a postman con el token.

### Parte 2 - Ponerle el candado al api gateway

Aca si hay que prender la RDS y poner el service en 1 tarea.

1. En API Gateway -> `persona-api` -> Authorization -> Manage authorizers cree uno:
   - tipo JWT
   - nombre `cognito-auth`
   - identity source: `$request.header.Authorization`
   - issuer: `https://cognito-idp.us-east-1.amazonaws.com/<user pool id>`
   - audience: el client id

   Ojo que el issuer no es el domain que puse en postman. El domain es para hacer login y el issuer es para verificar quien firmo el token.

2. En Attach authorizers to routes se lo puse a las dos rutas, el POST y el GET. Con solo crearlo no protege nada, hay que pegarselo a cada ruta.

### Como se que funciona

- GET sin token: 401
- GET con un token inventado: 401
- GET con mi token: 200 (o 404 si esa persona no existe)
- POST sin token: 401
- POST con mi token: 201

### Cosas para acordarme

- El token dura 1 hora. Si de un momento a otro me da 401 casi seguro se vencio, saco otro con Get New Access Token.
- `redirect_mismatch`: el callback en cognito no esta identico al de postman
- `invalid_scope`: falta marcar openid o email en el app client
- `invalid_client`: copie mal el client secret

## HU05 - Parameter Store y Secrets Manager

Hasta aca tenia la clave de la base escrita en el task definition y la podia ver cualquiera que lo abriera. La idea es guardar los valores aparte y en el task definition dejar solo la direccion de donde estan, ECS los va a buscar cuando prende el contenedor.

Lo normal (url, usuario, esquema) va en Parameter Store que es gratis, y la clave va en Secrets Manager que cobra 0.40 dolares al mes. Tampoco toque codigo porque spring ya leia las variables, le da igual quien se las ponga.

### Lo que hice

1. En Systems Manager -> Parameter Store cree tres parametros, standard y de tipo string:
   - `/persona/url_base_datos`: la url jdbc de la rds
   - `/persona/usuario_bd`: `postgres`
   - `/persona/esquema_bd`: `public`

2. En Secrets Manager cree `persona/db-password`, tipo other type of secret. En la pestana de texto no cifrado (plaintext) va **solo la clave**, sin llaves ni comillas.

3. ECS por defecto no puede leer nada de eso, asi que en IAM al role `ecsTaskExecutionRole` le puse una inline policy `persona-leer-config` con:
   - `ssm:GetParameters` sobre `parameter/persona/*`
   - `secretsmanager:GetSecretValue` sobre `secret:persona/db-password-*`

4. Cree una revision nueva del task definition y a las 4 variables les cambie el tipo de Value a ValueFrom, con el ARN de cada cosa:
   - `DB_URL` -> `url_base_datos`
   - `DB_USERNAME` -> `usuario_bd`
   - `DB_SCHEMA` -> `esquema_bd`
   - `DB_PASSWORD` -> el secreto

5. Actualice el service con la revision nueva, force new deployment y el health check grace period en 300.

### Cosas que me pasaron

- `password authentication failed for user "postgres"`: la clave me habia quedado mal en el secreto. La edite desde texto no cifrado dejando solo la clave (si se edita desde clave-valor la guarda como json).
- Spring arrancaba bien pero ECS mataba la tarea por los health checks. Se demora unos 45 segundos en prender y el target group necesitaba 5 checks buenos, uno cada 30 segundos. Lo deje en 2 checks buenos cada 15 segundos (3 malos para unhealthy, timeout 5) y el grace period en 300.
- `Target is in an Availability Zone that is not enabled for the load balancer`: el service me prendia el contenedor en zonas que el balanceador no tenia marcadas. En `persona-alb-int` -> network mapping le marque todas las zonas. Como es interno no tiene ips publicas, asi que no me cobran mas por eso.
- Cuando un despliegue falla ECS se devuelve solo a la revision anterior. Entonces que postman responda no quiere decir que haya quedado, hay que mirar que numero de revision esta corriendo. Y al reintentar hay que volver a escoger la revision nueva porque sale seleccionada la vieja.

### Como se que funciona

- El service dice que esta corriendo la revision nueva y el despliegue en realizado correctamente.
- En el task definition ya no se ve la clave, solo ARNs.
- En postman con token guarda y consulta, y sin token sigue dando 401.

### Cosas para acordarme

- ECS lee los valores solo cuando arranca el contenedor. Si cambio un parametro o la clave tengo que darle force new deployment.
- Las revisiones viejas del task definition siguen teniendo la clave a la vista, por eso hay que hacerles deregister y despues delete.

## HU06 - Logs, trazas y alarmas

La idea es poder ver que esta pasando con la api y que me avise al correo cuando algo ande mal, sin tener que estar mirando. Aca tampoco hice codigo.

### Lo que hice

1. Los logs de spring ya estaban, ECS los manda a CloudWatch en `/ecs/persona-service`.

2. Las trazas de las peticiones las active en el api gateway, porque lo que llega sin token se rebota ahi y en spring nunca aparece:
   - cree el grupo de registros `/apigw/persona-api` con retencion de 1 semana
   - en `persona-api` -> Monitor -> Logging active el access logging del stage `$default`, con el ARN de ese grupo y este formato:

   ```json
   {"id":"$context.requestId","hora":"$context.requestTime","ip":"$context.identity.sourceIp","ruta":"$context.routeKey","status":"$context.status","error":"$context.authorizer.error"}
   ```

3. En SNS cree un tema estandar `persona-alertas` y le puse una suscripcion con mi correo. Hay que darle confirm subscription en el correo que llega porque o sino no llega nada.

4. Cree dos alarmas en CloudWatch, las metricas estan en ApiGateway -> ApiId:

   | alarma | metrica | salta con | para que |
   |---|---|---|---|
   | `persona-api-4xx-alarma` | `4xx` | 10 o mas en 1 minuto | alguien intentando entrar sin permiso |
   | `persona-api-5xx-alarma` | `5xx` | 3 o mas en 1 minuto | la api esta caida |

   Las dos con estadistica suma, los datos que faltan tratados como correctos y avisando a `persona-alertas`.

### Algo que me paso

Las alarmas no saltaban. En nombre de la metrica me habia quedado `persona-api-4xx`, que no existe, la metrica se llama `4xx` a secas (y la otra `5xx`). Como no le llegaban datos se quedaban en correcto. Hay que escoger la metrica de la lista.

### Como se que funciona

- Para la de 4xx le pego 30 veces sin token:

  ```powershell
  1..30 | ForEach-Object { curl.exe -s -o NUL -w "%{http_code}`n" https://<invoke url>/api/v1/personas/12345 }
  ```

- Para la de 5xx pongo el service en 0 tareas y le hago el GET con token unas 10 veces, me da 503. Tiene que ser con token, sin token me da 401 y cuenta como 4xx. Al terminar lo vuelvo a poner en 1.

- En unos minutos cada alarma se pone en modo alarma y me llega el correo.

## HU07 - Lambdas con Serverless

Aca es un crud de usuarios (id, nombre y email) pero sin servidor, con lambdas. Una lambda es una funcion que AWS prende solo cuando le llega una peticion. Lo hice dos veces, una en noe y otra en java, cada una con su api gateway y sus 4 lambdas. Los usuarios van en memoria.

El api gateway no lo cree yo a mano, lo crea serverless (use la v3). En el `serverless.yml` esta esto:

```yaml
crearUsuario:
  handler: src/handlers/crearUsuario.handler
  events:
    - httpApi:
        method: POST
        path: /usuarios
```

El `httpApi` es el api gateway, `method` y `path` son la ruta y `handler` es el codigo que corre cuando llega esa ruta. Es lo mismo que hice por consola en la HU03 pero escrito en un archivo.

Cuando le doy deploy, serverless traduce el yml a una plantilla de cloudformation, sube el codigo a un bucket de s3 y cloudformation crea las lambdas, el api, las rutas, los roles y los logs.

### Lo que hice

1. A mi usuario `reto-cli` le puse `AdministratorAccess` mientras desplegaba, porque solo tenia permisos de ECR. Al terminar se lo quito.

2. Despliegue la de node, que no hay que compilar:

   ```powershell
   cd usuarios-lambda-node
   npx serverless@3 deploy --aws-profile reto
   ```

3. La de java si hay que compilarla primero, porque a lambda se le manda un zip con las clases y las librerias. El gradle wrapper se lo copie a persona-service. Compila para java 21 (`options.release = 21`), que es el runtime de la lambda.

   ```powershell
   cd usuarios-lambda-java
   .\gradlew buildZip
   npx serverless@3 deploy --aws-profile reto
   ```

4. Cada deploy imprime la url de su api. Esa la pongo de `base_url` en la coleccion de postman, sin el `/usuarios`.

### Como se que funciona

- `GET /usuarios`: 200 con Ana y Luis
- `POST /usuarios`: 201 con el usuario creado
- `PUT /usuarios/1`: 200 con el usuario actualizado
- `DELETE /usuarios/2`: 200 usuario eliminado

Y en la consola se ven las dos apis en API Gateway, las 8 funciones en Lambda y todo lo que creo cada deploy en CloudFormation -> pestana recursos.

### Cosas para acordarme

- Si creo un usuario y despues hago el GET no sale. No esta danado: son 4 lambdas y cada una tiene su propia memoria, lo guardo la del POST y me responde la del GET. En la vida real esto iria en una base de datos, por ejemplo dynamodb.
- La primera peticion se demora mas, es el cold start mientras AWS prende la lambda. En java se nota mas que en node.
- Si cambio codigo vuelvo a dar deploy (y en java, antes el `buildZip`).
- Para borrar todo lo que creo serverless: `npx serverless@3 remove --aws-profile reto` en cada carpeta. Para esto necesito los permisos otra vez.

## HU08 - DynamoDB

Aca quite lo de guardar en memoria y conecte las lambdas a dynamo, las de node y las de java a la misma tabla. La HU parece que se contradice porque pide que sea accesible desde todo el mundo y tambien que sea privada, pero son dos momentos: primero la conecte abierta y despues la cerre.

### Parte 1 - Conectarla

1. En DynamoDB cree la tabla `usuarios` con clave de particion `id` de tipo cadena y lo demas por defecto. `nombre` y `email` no se crean, en dynamo solo se define la llave.

2. En el codigo solo cambio la pieza que guardaba: `src/dynamo.js` en node y `UsuarioDynamo.java` en java. En node no hay que instalar el sdk, ya viene en lambda. En java si va en el `build.gradle`.

3. En los dos `serverless.yml` puse el nombre de la tabla como variable de entorno y le di permiso al rol de las lambdas, solo sobre esa tabla:
   - `dynamodb:Scan` para el GET
   - `dynamodb:PutItem` para el POST y el PUT
   - `dynamodb:DeleteItem` para el DELETE

4. Volvi a desplegar los dos (en java primero el `buildZip`), las urls no cambian.

### Parte 2 - Cerrarla

En la tabla -> Permisos le puse una politica basada en recursos que le niega a todo el mundo leer, escribir y borrar datos, menos a los dos roles de las lambdas:

- `Effect`: Deny
- `Principal`: `*`
- `Action`: GetItem, Query, Scan, PutItem, UpdateItem, DeleteItem, los de batch y los de PartiQL
- `Condition`: `ArnNotEquals` en `aws:PrincipalArn` con `usuarios-node-dev-us-east-1-lambdaRole` y `usuarios-java-dev-us-east-1-lambdaRole`

Ojo, no ponerle `dynamodb:*` en el action, porque ahi me niego tambien editar la politica y me quedo por fuera de la tabla.

### Como se que funciona

Antes de la politica:
- creo un usuario con la api de node y me sale en el GET de la de java, es la misma tabla
- desde mi pc `aws dynamodb scan --table-name usuarios --region us-east-1 --profile reto` me trae los usuarios

Despues de la politica:
- ese mismo scan me da `AccessDeniedException`, incluso con `reto-cli` que es administrador, porque un Deny le gana a cualquier Allow
- en la consola, explorar elementos me sale acceso denegado
- por postman siguen funcionando las dos apis

### Cosas para acordarme

- Si le cambio el rol a alguna lambda tengo que agregar el rol nuevo a la politica de la tabla, si no esa lambda deja de entrar.
- Para ver o borrar datos a mano tengo que quitar la politica un momento.

## HU09 - Correos con SQS y SNS

La idea es que cuando se crea un usuario me llegue un correo. El flujo queda asi:

```
postman -> crearUsuario -> dynamo
                |
               sqs  (la cola)
                |
          enviarCorreos  (la prende sqs cuando hay un mensaje)
                |
               sns -> mi correo
```

La cola esta en medio para que postman no tenga que esperar a que se mande el correo, y para que si el envio falla el mensaje no se pierda. Hay una cola para node y otra para java, y un solo tema de sns.

### Parte 1 - Que llegue el correo

1. En SQS cree `usuarios-node-cola` y `usuarios-java-cola`, estandar.

2. En SNS cree el tema estandar `usuarios-correos` con una suscripcion a mi correo, y le di confirm subscription.

3. Antes de desplegar, a la politica de la tabla le agregue los dos roles nuevos de crearUsuario (`usuarios-node-dev-crearUsuario` y `usuarios-java-dev-crearUsuario`), si no el POST se rompe.

4. En el codigo, crearUsuario manda el usuario a la cola despues de guardarlo, y hay una lambda nueva `enviarCorreos` que lee el mensaje y publica en sns. En el `serverless.yml` el evento `sqs` es el que hace que la cola prenda la lambda.

5. A esas dos lambdas les puse un rol propio en el `serverless.yml`. Por defecto serverless le da el mismo rol a todas, y ahi cualquiera podria entrar a la cola:
   - crearUsuario: `dynamodb:PutItem` y `sqs:SendMessage`
   - enviarCorreos: leer y borrar mensajes de su cola y `sns:Publish`

6. Desplegue los dos (en java primero el `buildZip`).

### Parte 2 - Dead letter queue

Si un mensaje falla 3 veces se va a otra cola, asi no se queda reintentando y lo puedo revisar.

1. Cree `usuarios-node-dlq` y `usuarios-java-dlq`, estandar, con retencion de 14 dias.
2. En cada cola principal -> editar -> cola de mensajes fallidos le puse su dlq, con 3 recepciones maximas. Se configura en la principal, no en la dlq. No hubo que tocar codigo.

Para probarla:
- le agrego una `x` al final a la variable `TEMA_ARN` de enviarCorreos, para que falle
- creo un usuario: da 201 igual, pero no llega el correo
- en unos 3 minutos el mensaje aparece en la dlq
- le quito la `x` y en la dlq le doy iniciar redireccionamiento de dlq, y me llega el correo que no habia llegado

### Parte 3 - Cerrar la cola y el sns

Lo mismo que hice con la tabla, politicas con `Deny` y `ArnNotEquals` sobre `aws:PrincipalArn`:

| recurso | accion | quien puede |
|---|---|---|
| cada cola principal | `sqs:SendMessage` | solo el crearUsuario de esa tecnologia |
| cada cola principal | `sqs:ReceiveMessage` y `sqs:DeleteMessage` | solo el enviarCorreos de esa tecnologia |
| tema `usuarios-correos` | `sns:Publish` | solo los dos enviarCorreos |

A las dlq no les puse politica porque esas las tengo que poder mirar yo.

### Como se que funciona

Antes de cerrar, desde mi pc podia hacer esto y me llegaban correos sin haber creado ningun usuario:

```powershell
aws sqs send-message --queue-url https://sqs.us-east-1.amazonaws.com/<cuenta>/usuarios-node-cola --message-body "{}" --region us-east-1 --profile reto
aws sns publish --topic-arn arn:aws:sns:us-east-1:<cuenta>:usuarios-correos --message "hola, no soy la lambda" --region us-east-1 --profile reto
```

Despues de cerrar:
- esos dos comandos me dan acceso denegado, aunque `reto-cli` sea administrador
- por postman, crear un usuario en node o en java da 201 y me llega el correo

### Cosas para acordarme

- Con la cola cerrada tampoco puedo redireccionar desde la dlq, porque eso es escribir en la cola principal. Si lo necesito quito la politica un momento.
- Si no llega el correo, mirar en orden: que la suscripcion este confirmada, spam, los logs de enviarCorreos en CloudWatch y la dlq.

## HU10 - DevOps, pipelines y Azure DevOps

Esta es de teoria.

DevOps es juntar al que hace el software con el que lo pone a funcionar, y automatizar lo que hay en el medio. No es una herramienta, es una forma de trabajar.

Un pipeline son pasos que corren solos y en orden cuando subo codigo, si uno falla se detiene. En este reto lo hice pero a mano:

| paso | lo que hice yo |
|---|---|
| 1. source | `git push` |
| 2. build | `.\gradlew buildZip` |
| 3. test | `.\gradlew test` |
| 4. analisis | sonarlint |
| 5. package | `docker build` |
| 6. publish | `docker push` a ECR |
| 7. deploy | actualizar el service en ECS |
| 8. monitor | logs y alarmas de cloudwatch |

Del 1 al 6 es CI (integracion continua) y el 7 es CD. Si queda listo pero una persona aprueba para que salga a produccion es continuous delivery, y si sale solo sin que nadie apruebe es continuous deployment.

### Como se mapea una HU en Azure DevOps

En Azure Boards va de grande a pequeno: epic -> feature -> user story -> tasks y bugs.

1. Boards -> Work items y abro la HU
2. En Assigned To me pongo yo
3. El state va de New a Active cuando empiezo, Resolved cuando termino y Closed cuando me la aprueban
4. En Iteration le pongo el sprint
5. Le creo las tasks hijas con las horas
6. En el commit pongo `AB#123` (con el numero de la HU) para que quede enlazado, asi es cuando el repo esta en github

## HU11 - Kubernetes con minikube

Kubernetes (k8s) es lo que se encarga de tener mis contenedores corriendo y de volver a levantarlos si se caen. Es lo mismo que hice con ECS pero en mi pc. Minikube es un cluster de k8s chiquito para practicar, y `kubectl` es el comando para hablarle.

Lo que aprendi y su equivalente en lo que ya habia hecho en aws:

| k8s | que es | en aws fue |
|---|---|---|
| Pod | mi contenedor corriendo | la tarea de ECS |
| Deployment | "quiero siempre 1 pod de esto" | el service de ECS con tareas deseadas 1 |
| Service | direccion fija para llegarle a los pods | el balanceador interno |
| ConfigMap | variables normales | parameter store |
| Secret | variables secretas | secrets manager |
| Ingress | la puerta de entrada, decide a donde va cada ruta | el api gateway |

Los yml estan en la carpeta `k8s/`: `configmap.yml`, `postgres.yml`, `persona-deployment.yml`, `persona-service.yml` y `persona-ingress.yml`.

### Parte 1: levantar la api

1. Abri docker desktop y puse `minikube start`. Con `kubectl get nodes` verifique que saliera `minikube Ready`. La primera vez no lo habia abierto y me salio "connection refused", era solo eso.
2. Minikube no ve las imagenes de mi docker, hay que pasarselas: `minikube image load persona-service:latest`. Si no existe se construye antes con `docker build -t persona-service -f persona-service/deployment/Dockerfile persona-service`.
3. El secret lo cree por comando y no en un yml para que la clave no se suba a github: `kubectl create secret generic persona-secret --from-literal=DB_USERNAME=postgres --from-literal='DB_PASSWORD=local123'`. Las comillas simples son por el `$` en powershell.
4. `kubectl apply -f k8s/configmap.yml`
5. `kubectl apply -f k8s/postgres.yml` y `kubectl wait --for=condition=ready pod -l app=postgres --timeout=180s` para esperar a que la base este lista antes de la api
6. `kubectl apply -f k8s/persona-deployment.yml` y `kubectl apply -f k8s/persona-service.yml`
7. `kubectl get pods` hasta que el de persona-service diga `1/1 Running`
8. `kubectl port-forward service/persona-service 8080:8080` y desde postman con `base_url` en `http://localhost:8080/api/v1` (sin token) guarde y consulte una persona

### Prueba: borrar un pod

Con `kubectl delete pod -l app=persona-service` borre el pod a proposito. El deployment creo otro solo con otro nombre, y los datos seguian porque estan en el pod de postgres, no en el de la api.

### Parte 2: ingress

1. `minikube addons enable ingress` y espere a que `kubectl get pods -n ingress-nginx` mostrara el controller en `1/1 Running`
2. `kubectl apply -f k8s/persona-ingress.yml`
3. En otra terminal `minikube tunnel` y la deje abierta
4. En postman con `base_url` en `http://localhost/api/v1` (sin el 8080) funciona

### Como ver los logs

- `kubectl logs deployment/persona-service --tail=50` los ultimos 50
- `kubectl logs -f deployment/persona-service` en vivo, se sale con ctrl + c
- `kubectl describe pod -l app=persona-service` muestra los eventos del pod, es lo primero que miro si no arranca
- `kubectl get all` para ver todo lo que hay

Errores que me pueden salir:
- `ErrImageNeverPull`: falta el `minikube image load`
- `CreateContainerConfigError`: falta el secret o el configmap
- `CrashLoopBackOff`: miro los logs, casi siempre es que no conecta a la base

Al terminar `minikube stop` para no gastar memoria.

## HU12 - CloudFormation sin serverless

Aca hice con CloudFormation lo mismo que antes hacia serverless y lo que cree a mano en la consola: la tabla de dynamo, las colas y el sns, las lambdas y el api. Serverless por debajo tambien genera un template de cloudformation, la diferencia es que ahora lo escribo yo y lo despliego con el aws cli.

Los templates estan en `cloudformation/`.

### Como los separe

Hice tres stacks, no uno:

| stack | template | que tiene |
|---|---|---|
| `usuarios-cf-base` | `base.yml` | la tabla `usuarios-cf` con su politica Deny, el tema sns y la suscripcion a mi correo |
| `usuarios-cf-node` | `usuarios-node.yml` | 3 roles, cola y dlq con su politica, las 5 lambdas, el evento sqs y el api |
| `usuarios-cf-java` | `usuarios-java.yml` | lo mismo pero con java |

La razon es que la tabla y el tema los usan node y java a la vez. Si fueran de un stack de node, borrar ese stack se llevaria la tabla de java. Los de node y java no se tocan entre si, asi puedo borrar uno sin dañar el otro. El base exporta el nombre y el arn de la tabla y el arn del tema, y los otros dos los leen con `ImportValue`. Por eso el base va primero.

Todo lo nuevo lleva `-cf` en el nombre (`usuarios-cf`, `usuarios-cf-node-cola`...) para no chocar con lo que ya tenia de serverless y de la consola, y no tuve que borrar nada.

### Pasos que hice

1. Le di `AdministratorAccess` a `reto-cli` de forma temporal, porque crear roles y stacks necesita mas permisos que los de ECR.
2. Valide el base: `aws cloudformation validate-template --template-body file://cloudformation/base.yml --profile reto --region us-east-1`
3. Cree un bucket de s3 para el codigo de las lambdas: `aws s3 mb s3://reto-aws-cf-<cuenta> --profile reto --region us-east-1`
4. Desplegue el base pasando mi correo como parametro (no lo deje escrito en el template): `aws cloudformation deploy --template-file cloudformation/base.yml --stack-name usuarios-cf-base --parameter-overrides CorreoDestino=<mi correo> --profile reto --region us-east-1`. Me llego un correo de aws y confirme la suscripcion.
5. Node: `aws cloudformation package` (zipea `src` y lo sube a s3, y deja un template con la ruta cambiada) y despues `aws cloudformation deploy` con `--capabilities CAPABILITY_NAMED_IAM`, porque crea roles con nombre propio.
6. Java: primero `.\gradlew buildZip` y luego el mismo package y deploy.
7. Saque la url de cada api con `aws cloudformation describe-stacks --stack-name usuarios-cf-node --query "Stacks[0].Outputs"` (y lo mismo con java).

### Que equivale a que

| lo que hacia antes | en el template |
|---|---|
| tabla en la consola | `AWS::DynamoDB::Table` con `ResourcePolicy` |
| cola, dlq y su politica | `AWS::SQS::Queue` con `RedrivePolicy`, y `AWS::SQS::QueuePolicy` |
| tema y suscripcion | `AWS::SNS::Topic`, `AWS::SNS::Subscription`, `AWS::SNS::TopicPolicy` |
| los roles propios del serverless.yml | `AWS::IAM::Role` |
| `functions:` del serverless.yml | `AWS::Lambda::Function` |
| el evento `sqs:` | `AWS::Lambda::EventSourceMapping` |
| el evento `httpApi:` | `AWS::ApiGatewayV2::Api`, `Stage`, `Integration`, `Route` y `AWS::Lambda::Permission` |

Esta ultima fila es la que serverless hacia solo y yo no veia: hay que crear la integracion, la ruta y ademas darle permiso al api gateway para invocar la lambda, si no da 500.

### Como se que funciona

- Los tres stacks quedaron en `CREATE_COMPLETE` y en la pestaña Resources se ve el orden en que los creo
- Por postman, crear, listar, actualizar y eliminar en las dos apis nuevas
- Al crear un usuario me llega el correo
- `aws dynamodb scan --table-name usuarios-cf --region us-east-1 --profile reto` me da `AccessDeniedException`, igual que en la HU08

#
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

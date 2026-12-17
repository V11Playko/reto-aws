package com.bootcamp.usuarios.repository;

import com.bootcamp.usuarios.model.Usuario;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

import java.util.List;
import java.util.Map;

public final class UsuarioDynamo {
    // Se crea una sola vez y se reutiliza mientras la lambda siga prendida
    private static final DynamoDbClient CLIENTE = DynamoDbClient.builder()
            .httpClientBuilder(UrlConnectionHttpClient.builder())
            .build();
    private static final String TABLA = System.getenv("TABLA_USUARIOS");

    private enum Columna {
        ID("id"),
        NOMBRE("nombre"),
        EMAIL("email");

        private final String nombre;

        Columna(String nombre) {
            this.nombre = nombre;
        }
    }

    private enum Condicion {
        NO_EXISTE("attribute_not_exists(id)"),
        EXISTE("attribute_exists(id)");

        private final String expresion;

        Condicion(String expresion) {
            this.expresion = expresion;
        }
    }

    private UsuarioDynamo() {
    }

    public static List<Usuario> listar() {
        return CLIENTE.scanPaginator(request -> request.tableName(TABLA))
                .items()
                .stream()
                .map(UsuarioDynamo::aUsuario)
                .toList();
    }

    // false si ya habia un usuario con ese id
    public static boolean crear(Usuario usuario) {
        return guardar(usuario, Condicion.NO_EXISTE);
    }

    // false si no existe
    public static boolean actualizar(Usuario usuario) {
        return guardar(usuario, Condicion.EXISTE);
    }

    // false si no existe
    public static boolean eliminar(String id) {
        try {
            CLIENTE.deleteItem(request -> request
                    .tableName(TABLA)
                    .key(Map.of(Columna.ID.nombre, AttributeValue.fromS(id)))
                    .conditionExpression(Condicion.EXISTE.expresion));
            return true;
        } catch (ConditionalCheckFailedException e) {
            return false;
        }
    }

    private static boolean guardar(Usuario usuario, Condicion condicion) {
        try {
            CLIENTE.putItem(request -> request
                    .tableName(TABLA)
                    .item(aItem(usuario))
                    .conditionExpression(condicion.expresion));
            return true;
        } catch (ConditionalCheckFailedException e) {
            return false;
        }
    }

    private static Map<String, AttributeValue> aItem(Usuario usuario) {
        return Map.of(
                Columna.ID.nombre, AttributeValue.fromS(usuario.getId()),
                Columna.NOMBRE.nombre, AttributeValue.fromS(usuario.getNombre()),
                Columna.EMAIL.nombre, AttributeValue.fromS(usuario.getEmail()));
    }

    private static Usuario aUsuario(Map<String, AttributeValue> item) {
        return new Usuario(
                texto(item, Columna.ID),
                texto(item, Columna.NOMBRE),
                texto(item, Columna.EMAIL));
    }

    private static String texto(Map<String, AttributeValue> item, Columna columna) {
        AttributeValue valor = item.get(columna.nombre);
        return valor == null ? null : valor.s();
    }
}

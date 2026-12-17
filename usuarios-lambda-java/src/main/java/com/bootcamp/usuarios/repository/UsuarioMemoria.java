package com.bootcamp.usuarios.repository;

import com.bootcamp.usuarios.model.Usuario;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Usuarios en memoria. Cada lambda tiene su propia copia y se pierde cuando AWS la apaga
public final class UsuarioMemoria {
    private static final Map<String, Usuario> USUARIOS = new ConcurrentHashMap<>();

    static {
        USUARIOS.put("1", new Usuario("1", "Ana Gomez", "ana@correo.com"));
        USUARIOS.put("2", new Usuario("2", "Luis Perez", "luis@correo.com"));
    }

    private UsuarioMemoria() {
    }

    public static List<Usuario> listar() {
        return new ArrayList<>(USUARIOS.values());
    }

    // false si ya habia un usuario con ese id
    public static boolean crear(Usuario usuario) {
        return USUARIOS.putIfAbsent(usuario.getId(), usuario) == null;
    }

    // false si no existe
    public static boolean actualizar(Usuario usuario) {
        return USUARIOS.replace(usuario.getId(), usuario) != null;
    }

    // false si no existe
    public static boolean eliminar(String id) {
        return USUARIOS.remove(id) != null;
    }
}

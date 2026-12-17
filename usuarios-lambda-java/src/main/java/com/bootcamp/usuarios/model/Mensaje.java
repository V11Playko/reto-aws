package com.bootcamp.usuarios.model;

public enum Mensaje {
    CUERPO_INVALIDO("El cuerpo debe ser un JSON valido"),
    CAMPOS_OBLIGATORIOS_CREAR("id, nombre y email son obligatorios"),
    CAMPOS_OBLIGATORIOS_ACTUALIZAR("nombre y email son obligatorios"),
    USUARIO_EXISTE("Ya existe un usuario con ese id"),
    USUARIO_NO_EXISTE("Usuario no encontrado"),
    USUARIO_ELIMINADO("Usuario eliminado");

    private final String texto;

    Mensaje(String texto) {
        this.texto = texto;
    }

    public String getTexto() {
        return texto;
    }
}

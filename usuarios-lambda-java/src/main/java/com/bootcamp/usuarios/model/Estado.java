package com.bootcamp.usuarios.model;

public enum Estado {
    OK(200),
    CREADO(201),
    PETICION_INVALIDA(400),
    NO_ENCONTRADO(404),
    CONFLICTO(409);

    private final int codigo;

    Estado(int codigo) {
        this.codigo = codigo;
    }

    public int getCodigo() {
        return codigo;
    }
}

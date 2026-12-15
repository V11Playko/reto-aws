package com.bootcamp.persona.api.config;

public class Constants {

    private Constants() {
    }

    public static final String RESPONSE_MESSAGE_KEY = "message";
    public static final String RESPONSE_ERROR_MESSAGE_KEY = "error";
    public static final String PERSONA_CREATED_MESSAGE = "Persona created successfully";
    public static final String PERSONA_NOT_FOUND_MESSAGE = "Persona not found";
    public static final String PERSONA_ALREADY_EXISTS_MESSAGE = "A persona with that identificacion already exists";
    public static final String INVALID_REQUEST_BODY_MESSAGE = "The request body is missing or malformed";
}

package com.bootcamp.persona.api.exceptionhandler;

import com.bootcamp.persona.model.exception.PersonaAlreadyExistsException;
import com.bootcamp.persona.model.exception.PersonaNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static com.bootcamp.persona.api.config.Constants.INVALID_REQUEST_BODY_MESSAGE;
import static com.bootcamp.persona.api.config.Constants.PERSONA_ALREADY_EXISTS_MESSAGE;
import static com.bootcamp.persona.api.config.Constants.PERSONA_NOT_FOUND_MESSAGE;
import static com.bootcamp.persona.api.config.Constants.RESPONSE_ERROR_MESSAGE_KEY;

@ControllerAdvice
public class ControllerAdvisor {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(Collections.singletonMap(RESPONSE_ERROR_MESSAGE_KEY, INVALID_REQUEST_BODY_MESSAGE));
    }

    @ExceptionHandler(PersonaNotFoundException.class)
    public ResponseEntity<Map<String, String>> handlePersonaNotFound(PersonaNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Collections.singletonMap(RESPONSE_ERROR_MESSAGE_KEY, PERSONA_NOT_FOUND_MESSAGE));
    }

    @ExceptionHandler(PersonaAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handlePersonaAlreadyExists(PersonaAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Collections.singletonMap(RESPONSE_ERROR_MESSAGE_KEY, PERSONA_ALREADY_EXISTS_MESSAGE));
    }
}

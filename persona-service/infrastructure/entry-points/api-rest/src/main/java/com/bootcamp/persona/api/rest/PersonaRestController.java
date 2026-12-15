package com.bootcamp.persona.api.rest;

import com.bootcamp.persona.api.dto.request.PersonaRequestDto;
import com.bootcamp.persona.api.dto.response.PersonaResponseDto;
import com.bootcamp.persona.api.handler.IPersonaHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Map;

import static com.bootcamp.persona.api.config.Constants.PERSONA_CREATED_MESSAGE;
import static com.bootcamp.persona.api.config.Constants.RESPONSE_MESSAGE_KEY;

@RestController
@RequestMapping("/api/v1/personas")
@RequiredArgsConstructor
public class PersonaRestController {

    private final IPersonaHandler personaHandler;

    @Operation(summary = "Save a new persona")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Persona created",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(example = "{\"message\": \"Persona created successfully\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid data", content = @Content),
            @ApiResponse(responseCode = "409", description = "Persona already exists", content = @Content)
    })
    @PostMapping
    public ResponseEntity<Map<String, String>> savePersona(@RequestBody @Valid PersonaRequestDto personaRequestDto) {
        personaHandler.savePersona(personaRequestDto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Collections.singletonMap(RESPONSE_MESSAGE_KEY, PERSONA_CREATED_MESSAGE));
    }

    @Operation(summary = "Get a persona by its identificacion")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Persona returned", content = @Content),
            @ApiResponse(responseCode = "404", description = "Persona not found", content = @Content)
    })
    @GetMapping("/{identificacion}")
    public ResponseEntity<PersonaResponseDto> findPersona(@PathVariable("identificacion") String identificacion) {
        return ResponseEntity.ok(personaHandler.findPersona(identificacion));
    }
}

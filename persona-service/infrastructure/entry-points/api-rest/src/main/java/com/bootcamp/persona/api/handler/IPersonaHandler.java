package com.bootcamp.persona.api.handler;

import com.bootcamp.persona.api.dto.request.PersonaRequestDto;
import com.bootcamp.persona.api.dto.response.PersonaResponseDto;

public interface IPersonaHandler {
    void savePersona(PersonaRequestDto personaRequestDto);

    PersonaResponseDto findPersona(String identificacion);
}

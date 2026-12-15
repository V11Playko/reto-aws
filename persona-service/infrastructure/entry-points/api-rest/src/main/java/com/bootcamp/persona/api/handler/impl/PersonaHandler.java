package com.bootcamp.persona.api.handler.impl;

import com.bootcamp.persona.api.dto.request.PersonaRequestDto;
import com.bootcamp.persona.api.dto.response.PersonaResponseDto;
import com.bootcamp.persona.api.handler.IPersonaHandler;
import com.bootcamp.persona.api.mapper.IPersonaRequestMapper;
import com.bootcamp.persona.api.mapper.IPersonaResponseMapper;
import com.bootcamp.persona.usecase.api.IPersonaServicePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PersonaHandler implements IPersonaHandler {

    private final IPersonaServicePort personaServicePort;
    private final IPersonaRequestMapper personaRequestMapper;
    private final IPersonaResponseMapper personaResponseMapper;

    @Override
    public void savePersona(PersonaRequestDto personaRequestDto) {
        personaServicePort.savePersona(personaRequestMapper.toPersona(personaRequestDto));
    }

    @Override
    public PersonaResponseDto findPersona(String identificacion) {
        return personaResponseMapper.toPersonaResponseDto(personaServicePort.findPersona(identificacion));
    }
}

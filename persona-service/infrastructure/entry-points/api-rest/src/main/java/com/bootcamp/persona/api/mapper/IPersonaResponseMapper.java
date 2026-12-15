package com.bootcamp.persona.api.mapper;

import com.bootcamp.persona.api.dto.response.PersonaResponseDto;
import com.bootcamp.persona.model.persona.Persona;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface IPersonaResponseMapper {

    PersonaResponseDto toPersonaResponseDto(Persona persona);
}

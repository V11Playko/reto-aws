package com.bootcamp.persona.jpa.mapper;

import com.bootcamp.persona.jpa.entity.PersonaEntity;
import com.bootcamp.persona.model.persona.Persona;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface IPersonaEntityMapper {

    PersonaEntity toEntity(Persona persona);

    Persona toPersonaModel(PersonaEntity personaEntity);
}

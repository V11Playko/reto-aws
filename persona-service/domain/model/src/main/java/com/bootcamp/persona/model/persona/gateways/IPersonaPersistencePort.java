package com.bootcamp.persona.model.persona.gateways;

import com.bootcamp.persona.model.persona.Persona;

import java.util.Optional;

public interface IPersonaPersistencePort {
    void savePersona(Persona persona);

    Optional<Persona> findPersonaByIdentificacion(String identificacion);

    boolean existsPersonaByIdentificacion(String identificacion);
}

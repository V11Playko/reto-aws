package com.bootcamp.persona.usecase.api;

import com.bootcamp.persona.model.persona.Persona;

public interface IPersonaServicePort {
    void savePersona(Persona persona);

    Persona findPersona(String identificacion);
}

package com.bootcamp.persona.usecase.persona;

import com.bootcamp.persona.model.exception.PersonaAlreadyExistsException;
import com.bootcamp.persona.model.exception.PersonaNotFoundException;
import com.bootcamp.persona.model.persona.Persona;
import com.bootcamp.persona.model.persona.gateways.IPersonaPersistencePort;
import com.bootcamp.persona.usecase.api.IPersonaServicePort;

public class PersonaUseCase implements IPersonaServicePort {

    private final IPersonaPersistencePort personaPersistencePort;

    public PersonaUseCase(IPersonaPersistencePort personaPersistencePort) {
        this.personaPersistencePort = personaPersistencePort;
    }

    @Override
    public void savePersona(Persona persona) {
        // la identificacion es la llave: no se permiten dos personas con la misma
        if (personaPersistencePort.existsPersonaByIdentificacion(persona.getIdentificacion())) {
            throw new PersonaAlreadyExistsException();
        }
        personaPersistencePort.savePersona(persona);
    }

    @Override
    public Persona findPersona(String identificacion) {
        return personaPersistencePort.findPersonaByIdentificacion(identificacion)
                .orElseThrow(PersonaNotFoundException::new);
    }
}

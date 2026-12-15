package com.bootcamp.persona.jpa.adapter;

import com.bootcamp.persona.jpa.mapper.IPersonaEntityMapper;
import com.bootcamp.persona.jpa.repository.IPersonaRepository;
import com.bootcamp.persona.model.persona.Persona;
import com.bootcamp.persona.model.persona.gateways.IPersonaPersistencePort;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class PersonaJpaAdapter implements IPersonaPersistencePort {

    private final IPersonaRepository personaRepository;
    private final IPersonaEntityMapper personaEntityMapper;

    @Override
    public void savePersona(Persona persona) {
        personaRepository.save(personaEntityMapper.toEntity(persona));
    }

    @Override
    public Optional<Persona> findPersonaByIdentificacion(String identificacion) {
        return personaRepository.findById(identificacion)
                .map(personaEntityMapper::toPersonaModel);
    }

    @Override
    public boolean existsPersonaByIdentificacion(String identificacion) {
        return personaRepository.existsById(identificacion);
    }
}

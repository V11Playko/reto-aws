package com.bootcamp.persona.config;

import com.bootcamp.persona.jpa.adapter.PersonaJpaAdapter;
import com.bootcamp.persona.jpa.mapper.IPersonaEntityMapper;
import com.bootcamp.persona.jpa.repository.IPersonaRepository;
import com.bootcamp.persona.model.persona.gateways.IPersonaPersistencePort;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class BeanConfiguration {
    private final IPersonaRepository personaRepository;
    private final IPersonaEntityMapper personaEntityMapper;

    @Bean
    public IPersonaPersistencePort personaPersistencePort() {
        return new PersonaJpaAdapter(personaRepository, personaEntityMapper);
    }
}

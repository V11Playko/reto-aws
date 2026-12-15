package com.bootcamp.persona.jpa.repository;

import com.bootcamp.persona.jpa.entity.PersonaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IPersonaRepository extends JpaRepository<PersonaEntity, String> {
}

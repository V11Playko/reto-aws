package com.bootcamp.persona.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PersonaRequestDto {

    @NotBlank(message = "Field 'identificacion' is required")
    @Pattern(regexp = "^\\d{5,15}$",
            message = "Field 'identificacion' must contain only numbers (between 5 and 15 digits)")
    private String identificacion;

    @NotBlank(message = "Field 'nombre' is required")
    @Size(max = 100, message = "Field 'nombre' must have at most 100 characters")
    private String nombre;

    @NotBlank(message = "Field 'email' is required")
    @Email(message = "Field 'email' must be a valid email")
    @Size(max = 150, message = "Field 'email' must have at most 150 characters")
    private String email;
}

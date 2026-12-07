package com.habito_controle.User.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Length;

public record UserRegisterDto(
        @NotBlank()
        @Size(min = 3, max = 100)
        String name,

        @Email()
        @NotBlank()
        String email,

        @NotBlank()
        @Size(min = 6)
        String password
) {}


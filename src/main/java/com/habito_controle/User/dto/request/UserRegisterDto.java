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

/*
* "O campo nome é obrigatório."
* "Nome deve ter no mínimo 3 caracteres e no máximo 100 caracteres."
*
* "Insira um e-mail válido."
* "O campo email é obrigatório."
*
* "O campo Senha é obrigatório."
* "O campo senha deve ter no mínimo 6 caracteres."
* */
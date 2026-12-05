package com.habito_controle.User.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ResendCodeDto(
        @NotBlank()
        @Email()
        String email
) {
}

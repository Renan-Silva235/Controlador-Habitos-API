package com.habito_controle.Auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginDto(
        @NotBlank()
        @Email()
        String email,

        @NotBlank()
        @Size(min = 6)
        String password,

        @NotBlank()
        @Size(max = 100)
        String deviceName,

        @NotBlank()
        String notificationToken
) {}

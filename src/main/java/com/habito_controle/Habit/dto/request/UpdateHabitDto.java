package com.habito_controle.Habit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateHabitDto(
        @NotBlank()
        @Size(min = 1, max = 100)
        String name
) {}
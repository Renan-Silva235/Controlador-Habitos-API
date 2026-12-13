package com.habito_controle.Habit.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record HabitResponseDto(
        UUID id,
        String name,
        LocalDateTime createdAt,
        boolean archived
) {}
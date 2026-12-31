package com.habito_controle.Habit.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record ArchivedHabitResponseDto(
        UUID id,
        String name,
        LocalDateTime createdAt,
        LocalDateTime archivedAt,
        int longestStreak,
        long relapseCount
) {}
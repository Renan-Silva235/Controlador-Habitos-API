package com.habito_controle.Habit.dto.response;

import com.habito_controle.DailyLog.enums.DailyLogStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record HabitResponseDto(
        UUID id,
        String name,
        LocalDateTime createdAt,
        boolean archived,
        int currentStreak,
        int longestStreak,
        DailyLogStatus lastLogStatus
) {}
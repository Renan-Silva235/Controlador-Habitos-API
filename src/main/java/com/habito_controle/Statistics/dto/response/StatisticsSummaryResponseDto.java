package com.habito_controle.Statistics.dto.response;

public record StatisticsSummaryResponseDto(
        int currentStreak,
        int longestStreak,
        long calmCount,
        long struggleCount,
        long relapseCount
) {}
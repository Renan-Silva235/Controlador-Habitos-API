package com.habito_controle.Statistics.dto.response;

import java.time.LocalDate;

public record WeekStatisticsResponseDto(
        LocalDate startDate,
        LocalDate endDate,
        long calmCount,
        long struggleCount,
        long relapseCount
) {}
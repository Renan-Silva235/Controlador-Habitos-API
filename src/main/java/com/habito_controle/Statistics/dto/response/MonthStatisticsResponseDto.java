package com.habito_controle.Statistics.dto.response;

import java.time.YearMonth;

public record MonthStatisticsResponseDto(
        YearMonth month,
        long calmCount,
        long struggleCount,
        long relapseCount
) {}
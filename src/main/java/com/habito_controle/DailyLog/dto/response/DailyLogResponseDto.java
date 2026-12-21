package com.habito_controle.DailyLog.dto.response;

import com.habito_controle.DailyLog.enums.DailyLogStatus;

import java.time.LocalDate;
import java.util.UUID;

public record DailyLogResponseDto(
        UUID id,
        LocalDate date,
        DailyLogStatus status
) {}
package com.habito_controle.DailyLog.dto.request;

import com.habito_controle.DailyLog.enums.DailyLogStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateDailyLogDto(
        @NotNull()
        LocalDate date,

        @NotNull()
        DailyLogStatus status
) {}
package com.habito_controle.DailyLog.dto.request;

import com.habito_controle.DailyLog.enums.DailyLogStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateDailyLogDto(
        @NotNull()
        DailyLogStatus status
) {}
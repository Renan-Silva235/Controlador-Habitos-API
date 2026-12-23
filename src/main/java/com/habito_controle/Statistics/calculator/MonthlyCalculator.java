package com.habito_controle.Statistics.calculator;

import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.enums.DailyLogStatus;
import com.habito_controle.Statistics.dto.response.MonthStatisticsResponseDto;

import java.time.YearMonth;
import java.util.List;

public class MonthlyCalculator {

    public static List<MonthStatisticsResponseDto> calculate(List<YearMonth> months, List<DailyLog> logs) {
        return months.stream()
                .map(month -> {
                    List<DailyLogStatus> statuses = logs.stream()
                            .filter(log -> YearMonth.from(log.getDate()).equals(month))
                            .map(DailyLog::getStatus)
                            .toList();

                    return new MonthStatisticsResponseDto(
                            month,
                            statuses.stream().filter(s -> s == DailyLogStatus.TRANQUILO).count(),
                            statuses.stream().filter(s -> s == DailyLogStatus.DIFICULDADE).count(),
                            statuses.stream().filter(s -> s == DailyLogStatus.RECAIDA).count()
                    );
                })
                .toList();
    }
}
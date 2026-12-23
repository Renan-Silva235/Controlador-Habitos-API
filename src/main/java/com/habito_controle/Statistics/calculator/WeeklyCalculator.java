package com.habito_controle.Statistics.calculator;

import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.enums.DailyLogStatus;
import com.habito_controle.Statistics.dto.response.WeekStatisticsResponseDto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

public class WeeklyCalculator {

    public static List<WeekStatisticsResponseDto> calculate(YearMonth month, List<DailyLog> logs) {
        List<WeekStatisticsResponseDto> weeks = new ArrayList<>();

        LocalDate monthEnd = month.atEndOfMonth();
        LocalDate weekStart = month.atDay(1);

        while (!weekStart.isAfter(monthEnd)) {
            LocalDate weekEnd = weekStart.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
            if (weekEnd.isAfter(monthEnd)) {
                weekEnd = monthEnd;
            }

            LocalDate start = weekStart;
            LocalDate end = weekEnd;

            List<DailyLogStatus> statuses = logs.stream()
                    .filter(log -> !log.getDate().isBefore(start) && !log.getDate().isAfter(end))
                    .map(DailyLog::getStatus)
                    .toList();

            weeks.add(new WeekStatisticsResponseDto(
                    start,
                    end,
                    statuses.stream().filter(s -> s == DailyLogStatus.TRANQUILO).count(),
                    statuses.stream().filter(s -> s == DailyLogStatus.DIFICULDADE).count(),
                    statuses.stream().filter(s -> s == DailyLogStatus.RECAIDA).count()
            ));

            weekStart = weekEnd.plusDays(1);
        }

        return weeks;
    }
}
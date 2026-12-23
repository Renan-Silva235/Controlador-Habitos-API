package com.habito_controle.Statistics.calculator;

import com.habito_controle.Statistics.dto.response.MonthStatisticsResponseDto;
import org.junit.jupiter.api.Test;
import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.enums.DailyLogStatus;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MonthlyCalculatorTest {

    @Test
    void calculate_shouldReturnZeroCountsInGivenOrder_whenThereAreNoLogs() {
        List<YearMonth> months = List.of(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12));

        List<MonthStatisticsResponseDto> response = MonthlyCalculator.calculate(months, List.of());

        assertEquals(3, response.size());
        assertEquals(YearMonth.of(2026, 10), response.get(0).month());
        assertEquals(YearMonth.of(2026, 12), response.get(2).month());

        for (MonthStatisticsResponseDto month : response) {
            assertEquals(0, month.calmCount());
            assertEquals(0, month.struggleCount());
            assertEquals(0, month.relapseCount());
        }
    }

    private DailyLog createLog(LocalDate date, DailyLogStatus status) {
        DailyLog dailyLog = new DailyLog();
        dailyLog.setDate(date);
        dailyLog.setStatus(status);
        return dailyLog;
    }

    @Test
    void calculate_shouldCountEachStatusInTheCorrectMonth_whenLogsExist() {
        List<YearMonth> months = List.of(YearMonth.of(2026, 11), YearMonth.of(2026, 12));

        List<DailyLog> logs = List.of(
                createLog(LocalDate.of(2026, 11, 30), DailyLogStatus.TRANQUILO),
                createLog(LocalDate.of(2026, 12, 1), DailyLogStatus.DIFICULDADE),
                createLog(LocalDate.of(2026, 12, 2), DailyLogStatus.RECAIDA),
                createLog(LocalDate.of(2026, 12, 3), DailyLogStatus.RECAIDA),
                createLog(LocalDate.of(2027, 1, 1), DailyLogStatus.TRANQUILO)
        );

        List<MonthStatisticsResponseDto> response = MonthlyCalculator.calculate(months, logs);

        assertEquals(1, response.get(0).calmCount());
        assertEquals(0, response.get(0).struggleCount());
        assertEquals(0, response.get(0).relapseCount());

        assertEquals(0, response.get(1).calmCount());
        assertEquals(1, response.get(1).struggleCount());
        assertEquals(2, response.get(1).relapseCount());
    }
}
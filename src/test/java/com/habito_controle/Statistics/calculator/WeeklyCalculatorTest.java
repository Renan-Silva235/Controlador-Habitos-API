package com.habito_controle.Statistics.calculator;

import com.habito_controle.Statistics.dto.response.WeekStatisticsResponseDto;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.enums.DailyLogStatus;

class WeeklyCalculatorTest {

    @Test
    void calculate_shouldSplitMonthIntoSundayToSaturdayWeeks_withZeroCounts_whenThereAreNoLogs() {
        List<WeekStatisticsResponseDto> weeks = WeeklyCalculator.calculate(YearMonth.of(2026, 12), List.of());

        assertEquals(5, weeks.size());

        assertEquals(LocalDate.of(2026, 12, 1), weeks.get(0).startDate());
        assertEquals(LocalDate.of(2026, 12, 5), weeks.get(0).endDate());

        assertEquals(LocalDate.of(2026, 12, 6), weeks.get(1).startDate());
        assertEquals(LocalDate.of(2026, 12, 12), weeks.get(1).endDate());

        assertEquals(LocalDate.of(2026, 12, 27), weeks.get(4).startDate());
        assertEquals(LocalDate.of(2026, 12, 31), weeks.get(4).endDate());

        for (WeekStatisticsResponseDto week : weeks) {
            assertEquals(0, week.calmCount());
            assertEquals(0, week.struggleCount());
            assertEquals(0, week.relapseCount());
        }
    }

    private DailyLog createLog(LocalDate date, DailyLogStatus status) {
        DailyLog dailyLog = new DailyLog();
        dailyLog.setDate(date);
        dailyLog.setStatus(status);
        return dailyLog;
    }

    @Test
    void calculate_shouldCountEachStatusInTheCorrectWeek_whenLogsExist() {
        List<DailyLog> logs = List.of(
                createLog(LocalDate.of(2026, 12, 1), DailyLogStatus.TRANQUILO),
                createLog(LocalDate.of(2026, 12, 5), DailyLogStatus.DIFICULDADE),
                createLog(LocalDate.of(2026, 12, 6), DailyLogStatus.RECAIDA),
                createLog(LocalDate.of(2026, 12, 12), DailyLogStatus.TRANQUILO),
                createLog(LocalDate.of(2026, 12, 31), DailyLogStatus.TRANQUILO)
        );

        List<WeekStatisticsResponseDto> weeks = WeeklyCalculator.calculate(YearMonth.of(2026, 12), logs);

        assertEquals(1, weeks.get(0).calmCount());
        assertEquals(1, weeks.get(0).struggleCount());
        assertEquals(0, weeks.get(0).relapseCount());

        assertEquals(1, weeks.get(1).calmCount());
        assertEquals(0, weeks.get(1).struggleCount());
        assertEquals(1, weeks.get(1).relapseCount());

        assertEquals(0, weeks.get(2).calmCount());

        assertEquals(1, weeks.get(4).calmCount());
    }
}
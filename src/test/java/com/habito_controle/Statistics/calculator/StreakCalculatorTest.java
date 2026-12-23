package com.habito_controle.Statistics.calculator;

import com.habito_controle.DailyLog.enums.DailyLogStatus;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StreakCalculatorTest {

    @Test
    void streaks_shouldBeZero_whenThereAreNoLogs() {
        List<DailyLogStatus> statuses = List.of();

        assertEquals(0, StreakCalculator.currentStreak(statuses));
        assertEquals(0, StreakCalculator.longestStreak(statuses));
    }

    @Test
    void streaks_shouldMatchDocumentationExample_whenRelapseBreaksStreak() {
        List<DailyLogStatus> statuses = new ArrayList<>();

        for (int i = 0; i < 20; i++) {
            statuses.add(DailyLogStatus.TRANQUILO);
        }
        statuses.add(DailyLogStatus.RECAIDA);
        statuses.add(DailyLogStatus.TRANQUILO);
        statuses.add(DailyLogStatus.TRANQUILO);
        statuses.add(DailyLogStatus.TRANQUILO);

        assertEquals(3, StreakCalculator.currentStreak(statuses));
        assertEquals(20, StreakCalculator.longestStreak(statuses));
    }

    @Test
    void streaks_shouldCountCalmAndStruggleDays_asDaysWithoutRelapse() {
        List<DailyLogStatus> statuses = List.of(
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.DIFICULDADE,
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.DIFICULDADE
        );

        assertEquals(4, StreakCalculator.currentStreak(statuses));
        assertEquals(4, StreakCalculator.longestStreak(statuses));
    }

    @Test
    void currentStreak_shouldBeZero_whenLastLogIsRelapse() {
        List<DailyLogStatus> statuses = List.of(
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.RECAIDA
        );

        assertEquals(0, StreakCalculator.currentStreak(statuses));
        assertEquals(3, StreakCalculator.longestStreak(statuses));
    }

    @Test
    void streaks_shouldBeZero_whenAllLogsAreRelapses() {
        List<DailyLogStatus> statuses = List.of(
                DailyLogStatus.RECAIDA,
                DailyLogStatus.RECAIDA,
                DailyLogStatus.RECAIDA
        );

        assertEquals(0, StreakCalculator.currentStreak(statuses));
        assertEquals(0, StreakCalculator.longestStreak(statuses));
    }

    @Test
    void longestStreak_shouldBeGreaterThanCurrent_whenBestStreakIsInThePast() {
        List<DailyLogStatus> statuses = List.of(
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.RECAIDA,
                DailyLogStatus.DIFICULDADE,
                DailyLogStatus.TRANQUILO
        );

        assertEquals(2, StreakCalculator.currentStreak(statuses));
        assertEquals(4, StreakCalculator.longestStreak(statuses));
    }
}
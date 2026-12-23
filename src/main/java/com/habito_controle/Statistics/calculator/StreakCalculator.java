package com.habito_controle.Statistics.calculator;

import com.habito_controle.DailyLog.enums.DailyLogStatus;

import java.util.List;

public class StreakCalculator {

    public static int currentStreak(List<DailyLogStatus> statuses) {
        int streak = 0;

        for (DailyLogStatus status : statuses) {
            if (status == DailyLogStatus.RECAIDA) {
                streak = 0;
            } else {
                streak++;
            }
        }

        return streak;
    }

    public static int longestStreak(List<DailyLogStatus> statuses) {
        int current = 0;
        int longest = 0;

        for (DailyLogStatus status : statuses) {
            if (status == DailyLogStatus.RECAIDA) {
                current = 0;
            } else {
                current++;
                longest = Math.max(longest, current);
            }
        }

        return longest;
    }
}
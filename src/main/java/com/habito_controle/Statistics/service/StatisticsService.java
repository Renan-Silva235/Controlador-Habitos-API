package com.habito_controle.Statistics.service;

import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.enums.DailyLogStatus;
import com.habito_controle.DailyLog.repository.DailyLogRepository;
import com.habito_controle.Enums.Codes;
import com.habito_controle.Exceptions.ResourceNotFoundException;
import com.habito_controle.Habit.repository.HabitRepository;
import com.habito_controle.Statistics.calculator.StreakCalculator;
import com.habito_controle.Statistics.dto.response.StatisticsSummaryResponseDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.habito_controle.Exceptions.BusinessException;
import com.habito_controle.Habit.entity.Habit;
import com.habito_controle.Statistics.calculator.WeeklyCalculator;
import com.habito_controle.Statistics.dto.response.WeekStatisticsResponseDto;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
public class StatisticsService {

    @Autowired
    private DailyLogRepository dailyLogRepository;

    @Autowired
    private HabitRepository habitRepository;

    @Transactional(readOnly = true)
    public StatisticsSummaryResponseDto summary(UUID userId, UUID habitId) {
        habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        List<DailyLog> logs = dailyLogRepository.findByHabit_IdOrderByDateAsc(habitId);
        List<DailyLogStatus> statuses = logs.stream().map(DailyLog::getStatus).toList();

        return new StatisticsSummaryResponseDto(
                StreakCalculator.currentStreak(statuses),
                StreakCalculator.longestStreak(statuses),
                statuses.stream().filter(s -> s == DailyLogStatus.TRANQUILO).count(),
                statuses.stream().filter(s -> s == DailyLogStatus.DIFICULDADE).count(),
                statuses.stream().filter(s -> s == DailyLogStatus.RECAIDA).count()
        );
    }

    @Transactional(readOnly = true)
    public List<WeekStatisticsResponseDto> weekly(UUID userId, UUID habitId, YearMonth month) {
        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        YearMonth currentMonth = YearMonth.now();
        YearMonth oldestAllowed = currentMonth.minusMonths(5);
        YearMonth habitCreationMonth = YearMonth.from(habit.getCreatedAt());

        if (month.isAfter(currentMonth) || month.isBefore(oldestAllowed) || month.isBefore(habitCreationMonth)) {
            throw new BusinessException(Codes.STATISTICS_MONTH_OUT_OF_RANGE);
        }

        List<DailyLog> logs = dailyLogRepository
                .findByHabit_IdAndDateBetweenOrderByDateAsc(habitId, month.atDay(1), month.atEndOfMonth());

        return WeeklyCalculator.calculate(month, logs);
    }
}
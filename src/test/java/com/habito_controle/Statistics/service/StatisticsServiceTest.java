package com.habito_controle.Statistics.service;

import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.enums.DailyLogStatus;
import com.habito_controle.DailyLog.repository.DailyLogRepository;
import com.habito_controle.Habit.entity.Habit;
import com.habito_controle.Habit.repository.HabitRepository;
import com.habito_controle.Statistics.dto.response.MonthStatisticsResponseDto;
import com.habito_controle.Statistics.dto.response.StatisticsSummaryResponseDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.habito_controle.Exceptions.ResourceNotFoundException;
import com.habito_controle.Statistics.dto.response.WeekStatisticsResponseDto;
import org.springframework.test.util.ReflectionTestUtils;
import com.habito_controle.Exceptions.BusinessException;
import java.time.LocalDateTime;
import java.time.YearMonth;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

    @Mock
    private DailyLogRepository dailyLogRepository;

    @Mock
    private HabitRepository habitRepository;

    @InjectMocks
    private StatisticsService statisticsService;

    private DailyLog createLog(DailyLogStatus status) {
        DailyLog dailyLog = new DailyLog();
        dailyLog.setStatus(status);
        return dailyLog;
    }

    @Test
    void summary_shouldCalculateStreaksAndCounts_whenHabitHasLogs() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(new Habit()));
        when(dailyLogRepository.findByHabit_IdOrderByDateAsc(habitId)).thenReturn(List.of(
                createLog(DailyLogStatus.TRANQUILO),
                createLog(DailyLogStatus.DIFICULDADE),
                createLog(DailyLogStatus.TRANQUILO),
                createLog(DailyLogStatus.RECAIDA),
                createLog(DailyLogStatus.TRANQUILO)
        ));

        StatisticsSummaryResponseDto response = statisticsService.summary(userId, habitId);

        assertEquals(1, response.currentStreak());
        assertEquals(3, response.longestStreak());
        assertEquals(3, response.calmCount());
        assertEquals(1, response.struggleCount());
        assertEquals(1, response.relapseCount());
    }

    @Test
    void summary_shouldReturnZeros_whenHabitHasNoLogs() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(new Habit()));
        when(dailyLogRepository.findByHabit_IdOrderByDateAsc(habitId)).thenReturn(List.of());

        StatisticsSummaryResponseDto response = statisticsService.summary(userId, habitId);

        assertEquals(0, response.currentStreak());
        assertEquals(0, response.longestStreak());
        assertEquals(0, response.calmCount());
        assertEquals(0, response.struggleCount());
        assertEquals(0, response.relapseCount());
    }

    @Test
    void summary_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> statisticsService.summary(userId, habitId));

        verify(dailyLogRepository, never()).findByHabit_IdOrderByDateAsc(any());
    }

    @Test
    void weekly_shouldReturnWeeksOfMonth_whenMonthIsCurrentMonth() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        YearMonth month = YearMonth.now();

        Habit habit = new Habit();
        ReflectionTestUtils.setField(habit, "createdAt", LocalDateTime.now().minusDays(60));

        DailyLog dailyLog = createLog(DailyLogStatus.TRANQUILO);
        dailyLog.setDate(month.atDay(1));

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByHabit_IdAndDateBetweenOrderByDateAsc(
                habitId, month.atDay(1), month.atEndOfMonth()))
                .thenReturn(List.of(dailyLog));

        List<WeekStatisticsResponseDto> response = statisticsService.weekly(userId, habitId, month);

        assertEquals(month.atDay(1), response.get(0).startDate());
        assertEquals(1, response.get(0).calmCount());
    }

    @Test
    void weekly_shouldThrowBusinessException_whenMonthIsInTheFuture() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        ReflectionTestUtils.setField(habit, "createdAt", LocalDateTime.now().minusDays(60));

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        assertThrows(BusinessException.class,
                () -> statisticsService.weekly(userId, habitId, YearMonth.now().plusMonths(1)));

        verify(dailyLogRepository, never()).findByHabit_IdAndDateBetweenOrderByDateAsc(any(), any(), any());
    }

    @Test
    void weekly_shouldThrowBusinessException_whenMonthIsOlderThanSixMonths() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        ReflectionTestUtils.setField(habit, "createdAt", LocalDateTime.now().minusYears(2));

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        assertThrows(BusinessException.class,
                () -> statisticsService.weekly(userId, habitId, YearMonth.now().minusMonths(6)));

        verify(dailyLogRepository, never()).findByHabit_IdAndDateBetweenOrderByDateAsc(any(), any(), any());
    }

    @Test
    void weekly_shouldThrowBusinessException_whenMonthIsBeforeHabitCreation() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        ReflectionTestUtils.setField(habit, "createdAt", LocalDateTime.now());

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        assertThrows(BusinessException.class,
                () -> statisticsService.weekly(userId, habitId, YearMonth.now().minusMonths(1)));

        verify(dailyLogRepository, never()).findByHabit_IdAndDateBetweenOrderByDateAsc(any(), any(), any());
    }

    @Test
    void weekly_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> statisticsService.weekly(userId, habitId, YearMonth.now()));

        verify(dailyLogRepository, never()).findByHabit_IdAndDateBetweenOrderByDateAsc(any(), any(), any());
    }

    @Test
    void monthly_shouldReturnOnlyCurrentMonth_whenHabitWasCreatedThisMonth() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        YearMonth currentMonth = YearMonth.now();

        Habit habit = new Habit();
        ReflectionTestUtils.setField(habit, "createdAt", LocalDateTime.now());

        DailyLog dailyLog = createLog(DailyLogStatus.RECAIDA);
        dailyLog.setDate(currentMonth.atDay(1));

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByHabit_IdAndDateBetweenOrderByDateAsc(
                habitId, currentMonth.atDay(1), currentMonth.atEndOfMonth()))
                .thenReturn(List.of(dailyLog));

        List<MonthStatisticsResponseDto> response = statisticsService.monthly(userId, habitId);

        assertEquals(1, response.size());
        assertEquals(currentMonth, response.get(0).month());
        assertEquals(1, response.get(0).relapseCount());
    }

    @Test
    void monthly_shouldReturnSixMonthsEndingInCurrentMonth_whenHabitIsOlderThanSixMonths() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        YearMonth currentMonth = YearMonth.now();
        YearMonth firstMonth = currentMonth.minusMonths(5);

        Habit habit = new Habit();
        ReflectionTestUtils.setField(habit, "createdAt", LocalDateTime.now().minusYears(2));

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByHabit_IdAndDateBetweenOrderByDateAsc(
                habitId, firstMonth.atDay(1), currentMonth.atEndOfMonth()))
                .thenReturn(List.of());

        List<MonthStatisticsResponseDto> response = statisticsService.monthly(userId, habitId);

        assertEquals(6, response.size());
        assertEquals(firstMonth, response.get(0).month());
        assertEquals(currentMonth, response.get(5).month());
    }

    @Test
    void monthly_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> statisticsService.monthly(userId, habitId));

        verify(dailyLogRepository, never()).findByHabit_IdAndDateBetweenOrderByDateAsc(any(), any(), any());
    }
}
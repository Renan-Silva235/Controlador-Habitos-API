package com.habito_controle.DailyLog.service;

import com.habito_controle.DailyLog.dto.request.CreateDailyLogDto;
import com.habito_controle.DailyLog.dto.request.UpdateDailyLogDto;
import com.habito_controle.DailyLog.dto.response.DailyLogResponseDto;
import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.enums.DailyLogStatus;
import com.habito_controle.DailyLog.repository.DailyLogRepository;
import com.habito_controle.Exceptions.ResourceNotFoundException;
import com.habito_controle.Habit.entity.Habit;
import com.habito_controle.Habit.repository.HabitRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import com.habito_controle.Exceptions.ApiException;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.time.YearMonth;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.habito_controle.Exceptions.BusinessException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
@ExtendWith(MockitoExtension.class)
class DailyLogServiceTest {

    @Mock
    private DailyLogRepository dailyLogRepository;

    @Mock
    private HabitRepository habitRepository;

    @InjectMocks
    private DailyLogService dailyLogService;

    private Habit createHabit(LocalDateTime createdAt) {
        Habit habit = new Habit();
        ReflectionTestUtils.setField(habit, "createdAt", createdAt);
        return habit;
    }

    @Test
    void create_shouldSaveLogAndReturnResponse_whenRequestIsValid() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(5));
        LocalDate date = LocalDate.now().minusDays(1);

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByHabit_IdAndDate(habitId, date)).thenReturn(Optional.empty());

        DailyLogResponseDto response = dailyLogService.create(userId, habitId,
                new CreateDailyLogDto(date, DailyLogStatus.TRANQUILO));

        assertEquals(date, response.date());
        assertEquals(DailyLogStatus.TRANQUILO, response.status());
        verify(dailyLogRepository).save(any(DailyLog.class));
    }

    @Test
    void create_shouldThrowBusinessException_whenHabitIsArchived() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(5));
        habit.setArchived(true);

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        assertThrows(BusinessException.class, () -> dailyLogService.create(userId, habitId,
                new CreateDailyLogDto(LocalDate.now(), DailyLogStatus.TRANQUILO)));

        verify(dailyLogRepository, never()).save(any(DailyLog.class));
    }

    @Test
    void create_shouldThrowBusinessException_whenDateIsInTheFuture() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(5));

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        assertThrows(BusinessException.class, () -> dailyLogService.create(userId, habitId,
                new CreateDailyLogDto(LocalDate.now().plusDays(1), DailyLogStatus.TRANQUILO)));

        verify(dailyLogRepository, never()).save(any(DailyLog.class));
    }

    @Test
    void create_shouldThrowBusinessException_whenDateIsBeforeHabitCreation() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(2));

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        assertThrows(BusinessException.class, () -> dailyLogService.create(userId, habitId,
                new CreateDailyLogDto(LocalDate.now().minusDays(5), DailyLogStatus.TRANQUILO)));

        verify(dailyLogRepository, never()).save(any(DailyLog.class));
    }

    @Test
    void create_shouldThrowConflict_whenLogAlreadyExistsForDate() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(5));
        LocalDate date = LocalDate.now().minusDays(1);

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByHabit_IdAndDate(habitId, date)).thenReturn(Optional.of(new DailyLog()));

        ApiException exception = assertThrows(ApiException.class, () -> dailyLogService.create(userId, habitId,
                new CreateDailyLogDto(date, DailyLogStatus.TRANQUILO)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(dailyLogRepository, never()).save(any(DailyLog.class));
    }

    @Test
    void create_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> dailyLogService.create(userId, habitId,
                new CreateDailyLogDto(LocalDate.now(), DailyLogStatus.TRANQUILO)));

        verify(dailyLogRepository, never()).save(any(DailyLog.class));
    }

    @Test
    void update_shouldChangeStatusAndSave_whenRequestIsValid() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        UUID logId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(5));

        DailyLog dailyLog = new DailyLog();
        dailyLog.setDate(LocalDate.now().minusDays(1));
        dailyLog.setStatus(DailyLogStatus.TRANQUILO);

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByIdAndHabit_Id(logId, habitId)).thenReturn(Optional.of(dailyLog));

        DailyLogResponseDto response = dailyLogService.update(userId, habitId, logId,
                new UpdateDailyLogDto(DailyLogStatus.RECAIDA));

        assertEquals(DailyLogStatus.RECAIDA, response.status());
        verify(dailyLogRepository).save(dailyLog);
    }

    @Test
    void update_shouldThrowBusinessException_whenHabitIsArchived() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        UUID logId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(5));
        habit.setArchived(true);

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        assertThrows(BusinessException.class, () -> dailyLogService.update(userId, habitId, logId,
                new UpdateDailyLogDto(DailyLogStatus.RECAIDA)));

        verify(dailyLogRepository, never()).save(any(DailyLog.class));
    }

    @Test
    void update_shouldThrowNotFound_whenLogDoesNotExistForHabit() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        UUID logId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(5));

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByIdAndHabit_Id(logId, habitId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> dailyLogService.update(userId, habitId, logId,
                new UpdateDailyLogDto(DailyLogStatus.RECAIDA)));

        verify(dailyLogRepository, never()).save(any(DailyLog.class));
    }

    @Test
    void update_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        UUID logId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> dailyLogService.update(userId, habitId, logId,
                new UpdateDailyLogDto(DailyLogStatus.RECAIDA)));

        verify(dailyLogRepository, never()).save(any(DailyLog.class));
    }

    @Test
    void listByMonth_shouldReturnMappedLogs_whenHabitBelongsToUser() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(40));
        YearMonth month = YearMonth.of(2026, 12);

        DailyLog dailyLog = new DailyLog();
        dailyLog.setDate(LocalDate.of(2026, 12, 10));
        dailyLog.setStatus(DailyLogStatus.DIFICULDADE);

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByHabit_IdAndDateBetweenOrderByDateAsc(
                habitId, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(dailyLog));

        List<DailyLogResponseDto> response = dailyLogService.listByMonth(userId, habitId, month);

        assertEquals(1, response.size());
        assertEquals(LocalDate.of(2026, 12, 10), response.get(0).date());
        assertEquals(DailyLogStatus.DIFICULDADE, response.get(0).status());
    }

    @Test
    void listByMonth_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> dailyLogService.listByMonth(userId, habitId, YearMonth.of(2026, 12)));

        verify(dailyLogRepository, never())
                .findByHabit_IdAndDateBetweenOrderByDateAsc(any(), any(), any());
    }

    @Test
    void listByMonth_shouldReturnLogs_whenHabitIsArchived() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();
        Habit habit = createHabit(LocalDateTime.now().minusDays(40));
        habit.setArchived(true);
        YearMonth month = YearMonth.of(2026, 12);

        DailyLog dailyLog = new DailyLog();
        dailyLog.setDate(LocalDate.of(2026, 12, 5));
        dailyLog.setStatus(DailyLogStatus.TRANQUILO);

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByHabit_IdAndDateBetweenOrderByDateAsc(
                habitId, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(dailyLog));

        List<DailyLogResponseDto> response = dailyLogService.listByMonth(userId, habitId, month);

        assertEquals(1, response.size());
        assertEquals(DailyLogStatus.TRANQUILO, response.get(0).status());
    }
}
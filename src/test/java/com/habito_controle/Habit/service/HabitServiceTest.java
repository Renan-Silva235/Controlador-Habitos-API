package com.habito_controle.Habit.service;

import com.habito_controle.DailyLog.repository.DailyLogRepository;
import com.habito_controle.Habit.dto.request.CreateHabitDto;
import com.habito_controle.Habit.dto.request.UpdateHabitDto;
import com.habito_controle.Habit.dto.response.ArchivedHabitResponseDto;
import com.habito_controle.Habit.dto.response.HabitResponseDto;
import com.habito_controle.Habit.entity.Habit;
import com.habito_controle.Habit.enums.HabitSortOrder;
import com.habito_controle.Habit.repository.HabitRepository;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.habito_controle.Exceptions.ResourceNotFoundException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;
import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.enums.DailyLogStatus;

import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.habito_controle.Exceptions.UnauthorizedException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class HabitServiceTest {

    @Mock
    private HabitRepository habitRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DailyLogRepository dailyLogRepository;

    @InjectMocks
    private HabitService habitService;

    @Test
    void create_shouldSaveHabitAndReturnResponse_whenUserExists() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        CreateHabitDto createHabitDto = new CreateHabitDto("  Redes sociais  ");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        HabitResponseDto response = habitService.create(userId, createHabitDto);

        assertEquals("Redes sociais", response.name());
        assertFalse(response.archived());
        verify(habitRepository).save(any(Habit.class));
    }

    @Test
    void create_shouldThrowUnauthorized_whenUserDoesNotExist() {
        UUID userId = UUID.randomUUID();
        CreateHabitDto createHabitDto = new CreateHabitDto("Redes sociais");

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> habitService.create(userId, createHabitDto));

        verify(habitRepository, never()).save(any(Habit.class));
    }

    @Test
    void list_shouldReturnMappedHabits_whenUserHasActiveHabits() {
        UUID userId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");

        when(habitRepository.findByUser_IdAndArchivedFalse(eq(userId), any(Sort.class)))
                .thenReturn(List.of(habit));

        List<HabitResponseDto> response = habitService.list(userId, null);

        assertEquals(1, response.size());
        assertEquals("Redes sociais", response.get(0).name());
        assertFalse(response.get(0).archived());
    }

    @Test
    void list_shouldUseAlphabeticalSort_whenSortParamIsAz() {
        UUID userId = UUID.randomUUID();

        when(habitRepository.findByUser_IdAndArchivedFalse(eq(userId), any(Sort.class)))
                .thenReturn(List.of());

        habitService.list(userId, "az");

        verify(habitRepository).findByUser_IdAndArchivedFalse(userId, HabitSortOrder.AZ.getSort());
    }

    @Test
    void list_shouldUseRecentSort_whenSortParamIsNull() {
        UUID userId = UUID.randomUUID();

        when(habitRepository.findByUser_IdAndArchivedFalse(eq(userId), any(Sort.class)))
                .thenReturn(List.of());

        habitService.list(userId, null);

        verify(habitRepository).findByUser_IdAndArchivedFalse(userId, HabitSortOrder.RECENT.getSort());
    }

    @Test
    void findById_shouldReturnHabit_whenHabitBelongsToUser() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        HabitResponseDto response = habitService.findById(userId, habitId);

        assertEquals("Redes sociais", response.name());
        assertFalse(response.archived());
    }

    @Test
    void findById_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> habitService.findById(userId, habitId));
    }

    @Test
    void update_shouldChangeNameAndSave_whenHabitBelongsToUser() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Nome antigo");

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        HabitResponseDto response = habitService.update(userId, habitId, new UpdateHabitDto("  Nome novo  "));

        assertEquals("Nome novo", response.name());
        verify(habitRepository).save(habit);
    }

    @Test
    void update_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> habitService.update(userId, habitId, new UpdateHabitDto("Nome novo")));

        verify(habitRepository, never()).save(any(Habit.class));
    }

    @Test
    void archive_shouldArchiveAndSave_whenHabitIsActive() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        HabitResponseDto response = habitService.archive(userId, habitId);

        assertTrue(response.archived());
        assertNotNull(habit.getArchivedAt());
        verify(habitRepository).save(habit);
    }

    @Test
    void archive_shouldNotSaveAgain_whenHabitIsAlreadyArchived() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");
        habit.setArchived(true);

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        HabitResponseDto response = habitService.archive(userId, habitId);

        assertTrue(response.archived());
        verify(habitRepository, never()).save(any(Habit.class));
    }

    @Test
    void archive_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> habitService.archive(userId, habitId));

        verify(habitRepository, never()).save(any(Habit.class));
    }

    @Test
    void restore_shouldRestoreAndSave_whenHabitIsArchived() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");
        habit.setArchived(true);
        habit.setArchivedAt(LocalDateTime.now());

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        HabitResponseDto response = habitService.restore(userId, habitId);

        assertFalse(response.archived());
        assertNull(habit.getArchivedAt());
        verify(habitRepository).save(habit);
    }

    @Test
    void restore_shouldNotSaveAgain_whenHabitIsAlreadyActive() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));

        HabitResponseDto response = habitService.restore(userId, habitId);

        assertFalse(response.archived());
        verify(habitRepository, never()).save(any(Habit.class));
    }

    @Test
    void restore_shouldThrowNotFound_whenHabitDoesNotBelongToUserOrDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> habitService.restore(userId, habitId));

        verify(habitRepository, never()).save(any(Habit.class));
    }

    @Test
    void listArchived_shouldReturnMappedArchivedHabits_whenUserHasArchivedHabits() {
        UUID userId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");
        habit.setArchived(true);
        habit.setArchivedAt(LocalDateTime.now());

        when(habitRepository.findByUser_IdAndArchivedTrue(eq(userId), any(Sort.class)))
                .thenReturn(List.of(habit));

        List<ArchivedHabitResponseDto> response = habitService.listArchived(userId);

        assertEquals(1, response.size());
        assertEquals("Redes sociais", response.get(0).name());
        assertNotNull(response.get(0).archivedAt());
    }

    @Test
    void listArchived_shouldReturnEmptyList_whenUserHasNoArchivedHabits() {
        UUID userId = UUID.randomUUID();

        when(habitRepository.findByUser_IdAndArchivedTrue(eq(userId), any(Sort.class)))
                .thenReturn(List.of());

        List<ArchivedHabitResponseDto> response = habitService.listArchived(userId);

        assertTrue(response.isEmpty());
    }

    @Test
    void findById_shouldReturnZeroStreaksAndNullLastLogStatus_whenHabitHasNoLogs() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");
        ReflectionTestUtils.setField(habit, "id", habitId);

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByHabit_IdOrderByDateAsc(habitId)).thenReturn(List.of());

        HabitResponseDto response = habitService.findById(userId, habitId);

        assertEquals(0, response.currentStreak());
        assertEquals(0, response.longestStreak());
        assertNull(response.lastLogStatus());
    }

    @Test
    void findById_shouldReturnStreaksAndLastLogStatus_whenLastLogIsRelapse() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");
        ReflectionTestUtils.setField(habit, "id", habitId);

        List<DailyLog> logs = List.of(
                createDailyLog(LocalDate.of(2026, 12, 1), DailyLogStatus.TRANQUILO),
                createDailyLog(LocalDate.of(2026, 12, 2), DailyLogStatus.DIFICULDADE),
                createDailyLog(LocalDate.of(2026, 12, 3), DailyLogStatus.TRANQUILO),
                createDailyLog(LocalDate.of(2026, 12, 4), DailyLogStatus.RECAIDA)
        );

        when(habitRepository.findByIdAndUser_Id(habitId, userId)).thenReturn(Optional.of(habit));
        when(dailyLogRepository.findByHabit_IdOrderByDateAsc(habitId)).thenReturn(logs);

        HabitResponseDto response = habitService.findById(userId, habitId);

        assertEquals(0, response.currentStreak());
        assertEquals(3, response.longestStreak());
        assertEquals(DailyLogStatus.RECAIDA, response.lastLogStatus());
    }

    private DailyLog createDailyLog(LocalDate date, DailyLogStatus status) {
        DailyLog dailyLog = new DailyLog();
        dailyLog.setDate(date);
        dailyLog.setStatus(status);
        return dailyLog;
    }

    @Test
    void list_shouldCalculateStreaksPerHabitWithSingleLogsQuery_whenUserHasSeveralHabits() {
        UUID userId = UUID.randomUUID();
        UUID habitIdA = UUID.randomUUID();
        UUID habitIdB = UUID.randomUUID();

        Habit habitA = new Habit();
        habitA.setName("Redes sociais");
        ReflectionTestUtils.setField(habitA, "id", habitIdA);

        Habit habitB = new Habit();
        habitB.setName("Cigarro");
        ReflectionTestUtils.setField(habitB, "id", habitIdB);

        DailyLog logA1 = createDailyLog(LocalDate.of(2026, 12, 1), DailyLogStatus.TRANQUILO);
        logA1.setHabit(habitA);
        DailyLog logA2 = createDailyLog(LocalDate.of(2026, 12, 2), DailyLogStatus.TRANQUILO);
        logA2.setHabit(habitA);

        when(habitRepository.findByUser_IdAndArchivedFalse(eq(userId), any(Sort.class)))
                .thenReturn(List.of(habitA, habitB));
        when(dailyLogRepository.findByHabit_IdInOrderByDateAsc(List.of(habitIdA, habitIdB)))
                .thenReturn(List.of(logA1, logA2));

        List<HabitResponseDto> response = habitService.list(userId, null);

        assertEquals(2, response.size());

        assertEquals("Redes sociais", response.get(0).name());
        assertEquals(2, response.get(0).currentStreak());
        assertEquals(2, response.get(0).longestStreak());
        assertEquals(DailyLogStatus.TRANQUILO, response.get(0).lastLogStatus());

        assertEquals("Cigarro", response.get(1).name());
        assertEquals(0, response.get(1).currentStreak());
        assertEquals(0, response.get(1).longestStreak());
        assertNull(response.get(1).lastLogStatus());

        verify(dailyLogRepository).findByHabit_IdInOrderByDateAsc(List.of(habitIdA, habitIdB));
        verify(dailyLogRepository, never()).findByHabit_IdOrderByDateAsc(any());
    }

    @Test
    void listArchived_shouldReturnZeroStreakAndRelapses_whenArchivedHabitHasNoLogs() {
        UUID userId = UUID.randomUUID();
        UUID habitId = UUID.randomUUID();

        Habit habit = new Habit();
        habit.setName("Redes sociais");
        habit.setArchived(true);
        habit.setArchivedAt(LocalDateTime.now());
        ReflectionTestUtils.setField(habit, "id", habitId);

        when(habitRepository.findByUser_IdAndArchivedTrue(eq(userId), any(Sort.class)))
                .thenReturn(List.of(habit));
        when(dailyLogRepository.findByHabit_IdInOrderByDateAsc(List.of(habitId)))
                .thenReturn(List.of());

        List<ArchivedHabitResponseDto> response = habitService.listArchived(userId);

        assertEquals(1, response.size());
        assertEquals(0, response.get(0).longestStreak());
        assertEquals(0, response.get(0).relapseCount());
    }

    @Test
    void listArchived_shouldCalculateLongestStreakAndRelapsesPerHabitWithSingleLogsQuery() {
        UUID userId = UUID.randomUUID();
        UUID habitIdA = UUID.randomUUID();
        UUID habitIdB = UUID.randomUUID();

        Habit habitA = new Habit();
        habitA.setName("Redes sociais");
        habitA.setArchived(true);
        habitA.setArchivedAt(LocalDateTime.now());
        ReflectionTestUtils.setField(habitA, "id", habitIdA);

        Habit habitB = new Habit();
        habitB.setName("Cigarro");
        habitB.setArchived(true);
        habitB.setArchivedAt(LocalDateTime.now());
        ReflectionTestUtils.setField(habitB, "id", habitIdB);

        DailyLogStatus[] statusesA = {
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.DIFICULDADE,
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.RECAIDA,
                DailyLogStatus.TRANQUILO,
                DailyLogStatus.RECAIDA
        };

        List<DailyLog> logs = new java.util.ArrayList<>();
        for (int i = 0; i < statusesA.length; i++) {
            DailyLog log = createDailyLog(LocalDate.of(2026, 12, 1).plusDays(i), statusesA[i]);
            log.setHabit(habitA);
            logs.add(log);
        }

        DailyLog logB = createDailyLog(LocalDate.of(2026, 12, 1), DailyLogStatus.RECAIDA);
        logB.setHabit(habitB);
        logs.add(logB);

        when(habitRepository.findByUser_IdAndArchivedTrue(eq(userId), any(Sort.class)))
                .thenReturn(List.of(habitA, habitB));
        when(dailyLogRepository.findByHabit_IdInOrderByDateAsc(List.of(habitIdA, habitIdB)))
                .thenReturn(logs);

        List<ArchivedHabitResponseDto> response = habitService.listArchived(userId);

        assertEquals(2, response.size());

        assertEquals("Redes sociais", response.get(0).name());
        assertEquals(3, response.get(0).longestStreak());
        assertEquals(2, response.get(0).relapseCount());

        assertEquals("Cigarro", response.get(1).name());
        assertEquals(0, response.get(1).longestStreak());
        assertEquals(1, response.get(1).relapseCount());

        verify(dailyLogRepository).findByHabit_IdInOrderByDateAsc(List.of(habitIdA, habitIdB));
        verify(dailyLogRepository, never()).findByHabit_IdOrderByDateAsc(any());
    }
}
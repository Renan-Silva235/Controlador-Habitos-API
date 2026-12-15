package com.habito_controle.Habit.service;

import com.habito_controle.Habit.dto.request.CreateHabitDto;
import com.habito_controle.Habit.dto.request.UpdateHabitDto;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.habito_controle.Exceptions.UnauthorizedException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
@ExtendWith(MockitoExtension.class)
class HabitServiceTest {

    @Mock
    private HabitRepository habitRepository;

    @Mock
    private UserRepository userRepository;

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
}
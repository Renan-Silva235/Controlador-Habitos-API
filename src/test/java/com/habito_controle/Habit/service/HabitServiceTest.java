package com.habito_controle.Habit.service;

import com.habito_controle.Habit.dto.request.CreateHabitDto;
import com.habito_controle.Habit.dto.response.HabitResponseDto;
import com.habito_controle.Habit.entity.Habit;
import com.habito_controle.Habit.repository.HabitRepository;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
}
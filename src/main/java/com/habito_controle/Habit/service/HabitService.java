package com.habito_controle.Habit.service;

import com.habito_controle.Enums.Codes;
import com.habito_controle.Exceptions.UnauthorizedException;
import com.habito_controle.Habit.dto.request.CreateHabitDto;
import com.habito_controle.Habit.dto.response.HabitResponseDto;
import com.habito_controle.Habit.entity.Habit;
import com.habito_controle.Habit.repository.HabitRepository;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.habito_controle.Habit.enums.HabitSortOrder;
import com.habito_controle.Exceptions.ResourceNotFoundException;
import java.util.List;
import java.util.UUID;
import com.habito_controle.Habit.dto.request.UpdateHabitDto;

@Service
public class HabitService {

    @Autowired
    private HabitRepository habitRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public HabitResponseDto create(UUID userId, CreateHabitDto createHabitDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException(Codes.UNAUTHORIZED_LOGIN));

        Habit habit = new Habit();
        habit.setUser(user);
        habit.setName(createHabitDto.name().trim());
        habitRepository.save(habit);

        return new HabitResponseDto(
                habit.getId(),
                habit.getName(),
                habit.getCreatedAt(),
                habit.isArchived()
        );
    }

    @Transactional(readOnly = true)
    public List<HabitResponseDto> list(UUID userId, String sortParam) {
        HabitSortOrder sortOrder = HabitSortOrder.fromParam(sortParam);

        return habitRepository.findByUser_IdAndArchivedFalse(userId, sortOrder.getSort())
                .stream()
                .map(habit -> new HabitResponseDto(
                        habit.getId(),
                        habit.getName(),
                        habit.getCreatedAt(),
                        habit.isArchived()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public HabitResponseDto findById(UUID userId, UUID habitId) {
        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        return new HabitResponseDto(
                habit.getId(),
                habit.getName(),
                habit.getCreatedAt(),
                habit.isArchived()
        );
    }

    @Transactional
    public HabitResponseDto update(UUID userId, UUID habitId, UpdateHabitDto updateHabitDto) {
        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        habit.setName(updateHabitDto.name().trim());
        habitRepository.save(habit);

        return new HabitResponseDto(
                habit.getId(),
                habit.getName(),
                habit.getCreatedAt(),
                habit.isArchived()
        );
    }
}
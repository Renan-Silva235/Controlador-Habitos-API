package com.habito_controle.Habit.service;

import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.enums.DailyLogStatus;
import com.habito_controle.DailyLog.repository.DailyLogRepository;
import com.habito_controle.Enums.Codes;
import com.habito_controle.Exceptions.ResourceNotFoundException;
import com.habito_controle.Exceptions.UnauthorizedException;
import com.habito_controle.Habit.dto.request.CreateHabitDto;
import com.habito_controle.Habit.dto.request.UpdateHabitDto;
import com.habito_controle.Habit.dto.response.ArchivedHabitResponseDto;
import com.habito_controle.Habit.dto.response.HabitResponseDto;
import com.habito_controle.Habit.entity.Habit;
import com.habito_controle.Habit.enums.HabitSortOrder;
import com.habito_controle.Habit.repository.HabitRepository;
import com.habito_controle.Statistics.calculator.StreakCalculator;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class HabitService {

    @Autowired
    private HabitRepository habitRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DailyLogRepository dailyLogRepository;

    @Transactional
    public HabitResponseDto create(UUID userId, CreateHabitDto createHabitDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException(Codes.UNAUTHORIZED_LOGIN));

        Habit habit = new Habit();
        habit.setUser(user);
        habit.setName(createHabitDto.name().trim());
        habitRepository.save(habit);

        return toResponse(habit, List.of());
    }

    @Transactional(readOnly = true)
    public List<HabitResponseDto> list(UUID userId, String sortParam) {
        HabitSortOrder sortOrder = HabitSortOrder.fromParam(sortParam);

        List<Habit> habits = habitRepository.findByUser_IdAndArchivedFalse(userId, sortOrder.getSort());

        if (habits.isEmpty()) {
            return List.of();
        }

        List<UUID> habitIds = habits.stream().map(Habit::getId).toList();

        Map<UUID, List<DailyLog>> logsByHabit = dailyLogRepository
                .findByHabit_IdInOrderByDateAsc(habitIds)
                .stream()
                .collect(Collectors.groupingBy(log -> log.getHabit().getId()));

        return habits.stream()
                .map(habit -> toResponse(habit, logsByHabit.getOrDefault(habit.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public HabitResponseDto findById(UUID userId, UUID habitId) {
        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        return toResponseWithLogs(habit);
    }

    @Transactional
    public HabitResponseDto update(UUID userId, UUID habitId, UpdateHabitDto updateHabitDto) {
        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        habit.setName(updateHabitDto.name().trim());
        habitRepository.save(habit);

        return toResponseWithLogs(habit);
    }

    @Transactional
    public HabitResponseDto archive(UUID userId, UUID habitId) {
        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        if (!habit.isArchived()) {
            habit.setArchived(true);
            habit.setArchivedAt(LocalDateTime.now());
            habitRepository.save(habit);
        }

        return toResponseWithLogs(habit);
    }

    @Transactional
    public HabitResponseDto restore(UUID userId, UUID habitId) {
        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        if (habit.isArchived()) {
            habit.setArchived(false);
            habit.setArchivedAt(null);
            habitRepository.save(habit);
        }

        return toResponseWithLogs(habit);
    }

    @Transactional(readOnly = true)
    public List<ArchivedHabitResponseDto> listArchived(UUID userId) {
        List<Habit> habits = habitRepository
                .findByUser_IdAndArchivedTrue(userId, Sort.by(Sort.Direction.DESC, "archivedAt"));

        if (habits.isEmpty()) {
            return List.of();
        }

        List<UUID> habitIds = habits.stream().map(Habit::getId).toList();

        Map<UUID, List<DailyLog>> logsByHabit = dailyLogRepository
                .findByHabit_IdInOrderByDateAsc(habitIds)
                .stream()
                .collect(Collectors.groupingBy(log -> log.getHabit().getId()));

        return habits.stream()
                .map(habit -> {
                    List<DailyLogStatus> statuses = logsByHabit.getOrDefault(habit.getId(), List.of())
                            .stream()
                            .map(DailyLog::getStatus)
                            .toList();

                    return new ArchivedHabitResponseDto(
                            habit.getId(),
                            habit.getName(),
                            habit.getCreatedAt(),
                            habit.getArchivedAt(),
                            StreakCalculator.longestStreak(statuses),
                            statuses.stream().filter(status -> status == DailyLogStatus.RECAIDA).count()
                    );
                })
                .toList();
    }

    private HabitResponseDto toResponseWithLogs(Habit habit) {
        return toResponse(habit, dailyLogRepository.findByHabit_IdOrderByDateAsc(habit.getId()));
    }

    private HabitResponseDto toResponse(Habit habit, List<DailyLog> logsOrderedByDate) {
        List<DailyLogStatus> statuses = logsOrderedByDate.stream()
                .map(DailyLog::getStatus)
                .toList();

        DailyLogStatus lastLogStatus = statuses.isEmpty() ? null : statuses.get(statuses.size() - 1);

        return new HabitResponseDto(
                habit.getId(),
                habit.getName(),
                habit.getCreatedAt(),
                habit.isArchived(),
                StreakCalculator.currentStreak(statuses),
                StreakCalculator.longestStreak(statuses),
                lastLogStatus
        );
    }
}
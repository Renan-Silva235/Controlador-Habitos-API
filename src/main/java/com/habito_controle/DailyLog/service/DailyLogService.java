package com.habito_controle.DailyLog.service;

import com.habito_controle.DailyLog.dto.request.CreateDailyLogDto;
import com.habito_controle.DailyLog.dto.response.DailyLogResponseDto;
import com.habito_controle.DailyLog.entity.DailyLog;
import com.habito_controle.DailyLog.repository.DailyLogRepository;
import com.habito_controle.Enums.Codes;
import com.habito_controle.Exceptions.ApiException;
import com.habito_controle.Exceptions.BusinessException;
import com.habito_controle.Exceptions.ResourceNotFoundException;
import com.habito_controle.Habit.entity.Habit;
import com.habito_controle.Habit.repository.HabitRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.habito_controle.DailyLog.dto.request.UpdateDailyLogDto;
import java.time.LocalDate;
import java.util.UUID;
import java.time.YearMonth;
import java.util.List;

@Service
public class DailyLogService {

    @Autowired
    private DailyLogRepository dailyLogRepository;

    @Autowired
    private HabitRepository habitRepository;

    @Transactional
    public DailyLogResponseDto create(UUID userId, UUID habitId, CreateDailyLogDto createDailyLogDto) {
        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        if (habit.isArchived()) {
            throw new BusinessException(Codes.HABIT_ARCHIVED);
        }

        LocalDate date = createDailyLogDto.date();

        if (date.isAfter(LocalDate.now())) {
            throw new BusinessException(Codes.DAILY_LOG_FUTURE_DATE);
        }

        if (date.isBefore(habit.getCreatedAt().toLocalDate())) {
            throw new BusinessException(Codes.DAILY_LOG_BEFORE_HABIT_CREATION);
        }

        if (dailyLogRepository.findByHabit_IdAndDate(habitId, date).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, Codes.DAILY_LOG_ALREADY_EXISTS);
        }

        DailyLog dailyLog = new DailyLog();
        dailyLog.setHabit(habit);
        dailyLog.setDate(date);
        dailyLog.setStatus(createDailyLogDto.status());
        dailyLogRepository.save(dailyLog);

        return new DailyLogResponseDto(
                dailyLog.getId(),
                dailyLog.getDate(),
                dailyLog.getStatus()
        );
    }

    @Transactional
    public DailyLogResponseDto update(UUID userId, UUID habitId, UUID logId, UpdateDailyLogDto updateDailyLogDto) {
        Habit habit = habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        if (habit.isArchived()) {
            throw new BusinessException(Codes.HABIT_ARCHIVED);
        }

        DailyLog dailyLog = dailyLogRepository.findByIdAndHabit_Id(logId, habitId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.DAILY_LOG_NOT_FOUND));

        dailyLog.setStatus(updateDailyLogDto.status());
        dailyLogRepository.save(dailyLog);

        return new DailyLogResponseDto(
                dailyLog.getId(),
                dailyLog.getDate(),
                dailyLog.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public List<DailyLogResponseDto> listByMonth(UUID userId, UUID habitId, YearMonth month) {
        habitRepository.findByIdAndUser_Id(habitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Codes.HABIT_NOT_FOUND));

        return dailyLogRepository
                .findByHabit_IdAndDateBetweenOrderByDateAsc(habitId, month.atDay(1), month.atEndOfMonth())
                .stream()
                .map(dailyLog -> new DailyLogResponseDto(
                        dailyLog.getId(),
                        dailyLog.getDate(),
                        dailyLog.getStatus()
                ))
                .toList();
    }
}
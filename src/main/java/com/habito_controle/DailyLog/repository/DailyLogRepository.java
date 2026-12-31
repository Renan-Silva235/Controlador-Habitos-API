package com.habito_controle.DailyLog.repository;

import com.habito_controle.DailyLog.entity.DailyLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyLogRepository extends JpaRepository<DailyLog, UUID> {

    Optional<DailyLog> findByHabit_IdAndDate(UUID habitId, LocalDate date);

    Optional<DailyLog> findByIdAndHabit_Id(UUID id, UUID habitId);

    List<DailyLog> findByHabit_IdAndDateBetweenOrderByDateAsc(UUID habitId, LocalDate start, LocalDate end);

    List<DailyLog> findByHabit_IdOrderByDateAsc(UUID habitId);

    List<DailyLog> findByHabit_IdInOrderByDateAsc(Collection<UUID> habitIds);
}
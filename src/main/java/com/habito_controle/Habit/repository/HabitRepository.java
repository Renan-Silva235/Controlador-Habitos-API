package com.habito_controle.Habit.repository;

import com.habito_controle.Habit.entity.Habit;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HabitRepository extends JpaRepository<Habit, UUID> {

    List<Habit> findByUser_IdAndArchivedFalse(UUID userId, Sort sort);

    List<Habit> findByUser_IdAndArchivedTrue(UUID userId, Sort sort);

    Optional<Habit> findByIdAndUser_Id(UUID id, UUID userId);
}
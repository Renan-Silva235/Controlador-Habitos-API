package com.habito_controle.DailyLog.entity;

import com.habito_controle.DailyLog.enums.DailyLogStatus;
import com.habito_controle.Habit.entity.Habit;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "registros_diarios")
public class DailyLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "habito_id", nullable = false)
    private Habit habit;

    @Column(name = "data", nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DailyLogStatus status;

    @Column(name = "data_atualizacao")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }

    public Habit getHabit() { return habit; }
    public void setHabit(Habit habit) { this.habit = habit; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public DailyLogStatus getStatus() { return status; }
    public void setStatus(DailyLogStatus status) { this.status = status; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
package com.habito_controle.Habit.controller;

import com.habito_controle.Habit.dto.request.CreateHabitDto;
import com.habito_controle.Habit.dto.response.HabitResponseDto;
import com.habito_controle.Habit.service.HabitService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;
import java.util.UUID;
import com.habito_controle.Habit.dto.request.UpdateHabitDto;
import org.springframework.web.bind.annotation.PutMapping;
import com.habito_controle.Habit.dto.response.ArchivedHabitResponseDto;

@RestController
@RequestMapping("/habits")
public class HabitController {

    @Autowired
    private HabitService habitService;

    @PostMapping
    public ResponseEntity<HabitResponseDto> create(Authentication authentication,
                                                   @RequestBody @Valid CreateHabitDto createHabitDto) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(habitService.create(userId, createHabitDto));
    }

    @GetMapping
    public ResponseEntity<List<HabitResponseDto>> list(Authentication authentication,
                                                       @RequestParam(name = "sort", required = false) String sort) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(habitService.list(userId, sort));
    }

    @GetMapping("/{id}")
    public ResponseEntity<HabitResponseDto> findById(Authentication authentication,
                                                     @PathVariable UUID id) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(habitService.findById(userId, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<HabitResponseDto> update(Authentication authentication,
                                                   @PathVariable UUID id,
                                                   @RequestBody @Valid UpdateHabitDto updateHabitDto) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(habitService.update(userId, id, updateHabitDto));
    }

    @PostMapping("/{id}/archive")
    public ResponseEntity<HabitResponseDto> archive(Authentication authentication,
                                                    @PathVariable UUID id) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(habitService.archive(userId, id));
    }

    @PostMapping("/{id}/restore")
    public ResponseEntity<HabitResponseDto> restore(Authentication authentication,
                                                    @PathVariable UUID id) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(habitService.restore(userId, id));
    }

    @GetMapping("/archived")
    public ResponseEntity<List<ArchivedHabitResponseDto>> listArchived(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(habitService.listArchived(userId));
    }
}
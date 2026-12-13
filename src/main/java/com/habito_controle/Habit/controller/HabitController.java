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

import java.util.UUID;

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
}
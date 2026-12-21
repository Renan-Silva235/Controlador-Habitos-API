package com.habito_controle.DailyLog.controller;

import com.habito_controle.DailyLog.dto.request.CreateDailyLogDto;
import com.habito_controle.DailyLog.dto.response.DailyLogResponseDto;
import com.habito_controle.DailyLog.service.DailyLogService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.habito_controle.DailyLog.dto.request.UpdateDailyLogDto;
import org.springframework.web.bind.annotation.PutMapping;
import java.util.UUID;

@RestController
@RequestMapping("/habits/{habitId}/logs")
public class DailyLogController {

    @Autowired
    private DailyLogService dailyLogService;

    @PostMapping
    public ResponseEntity<DailyLogResponseDto> create(Authentication authentication,
                                                      @PathVariable UUID habitId,
                                                      @RequestBody @Valid CreateDailyLogDto createDailyLogDto) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(dailyLogService.create(userId, habitId, createDailyLogDto));
    }

    @PutMapping("/{logId}")
    public ResponseEntity<DailyLogResponseDto> update(Authentication authentication,
                                                      @PathVariable UUID habitId,
                                                      @PathVariable UUID logId,
                                                      @RequestBody @Valid UpdateDailyLogDto updateDailyLogDto) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(dailyLogService.update(userId, habitId, logId, updateDailyLogDto));
    }
}
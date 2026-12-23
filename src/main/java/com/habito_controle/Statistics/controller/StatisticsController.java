package com.habito_controle.Statistics.controller;

import com.habito_controle.Statistics.dto.response.StatisticsSummaryResponseDto;
import com.habito_controle.Statistics.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.habito_controle.Statistics.dto.response.WeekStatisticsResponseDto;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestParam;
import com.habito_controle.Statistics.dto.response.MonthStatisticsResponseDto;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/habits/{habitId}/statistics")
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    @GetMapping("/summary")
    public ResponseEntity<StatisticsSummaryResponseDto> summary(Authentication authentication,
                                                                @PathVariable UUID habitId) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(statisticsService.summary(userId, habitId));
    }

    @GetMapping("/weekly")
    public ResponseEntity<List<WeekStatisticsResponseDto>> weekly(Authentication authentication,
                                                                  @PathVariable UUID habitId,
                                                                  @RequestParam(name = "month")
                                                                  @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(statisticsService.weekly(userId, habitId, month));
    }

    @GetMapping("/monthly")
    public ResponseEntity<List<MonthStatisticsResponseDto>> monthly(Authentication authentication,
                                                                    @PathVariable UUID habitId) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(statisticsService.monthly(userId, habitId));
    }
}
package com.healthcare.controller;

import com.healthcare.dto.response.ApiResponse;
import com.healthcare.dto.response.DoctorStatisticsResponse;
import com.healthcare.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistics")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Statistics", description = "Aggregated reporting")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/doctor/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('DOCTOR') and #id == principal.doctorId)")
    @Operation(summary = "Get aggregated statistics for a doctor (owner or admin)")
    public ResponseEntity<ApiResponse<DoctorStatisticsResponse>> doctorStatistics(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.of(statisticsService.getDoctorStatistics(id)));
    }
}

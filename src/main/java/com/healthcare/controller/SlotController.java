package com.healthcare.controller;

import com.healthcare.dto.request.GenerateSlotRequest;
import com.healthcare.dto.response.ApiResponse;
import com.healthcare.dto.response.TimeSlotResponse;
import com.healthcare.service.SlotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/slots")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Slots", description = "Time slot generation and availability")
public class SlotController {

    private final SlotService slotService;

    public SlotController(SlotService slotService) {
        this.slotService = slotService;
    }

    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR')")
    @Operation(summary = "Generate a doctor's daily slots (admin or owning doctor)")
    public ResponseEntity<ApiResponse<List<TimeSlotResponse>>> generate(@Valid @RequestBody GenerateSlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of("Slots generated", slotService.generateSlots(request)));
    }

    @GetMapping("/{doctorId}/{date}")
    @Operation(summary = "Get a doctor's slots for a date")
    public ResponseEntity<ApiResponse<List<TimeSlotResponse>>> slots(
            @PathVariable Long doctorId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.of(slotService.getAvailability(doctorId, date)));
    }
}

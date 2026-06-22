package com.healthcare.controller;

import com.healthcare.dto.request.ConsultationFeeUpdateRequest;
import com.healthcare.dto.request.DoctorLeaveRequest;
import com.healthcare.dto.request.DoctorRequest;
import com.healthcare.dto.response.DoctorLeaveResponse;
import com.healthcare.dto.response.DoctorResponse;
import com.healthcare.dto.response.DoctorStatisticsResponse;
import com.healthcare.dto.response.PageResponse;
import com.healthcare.dto.response.TimeSlotResponse;
import com.healthcare.service.AppointmentService;
import com.healthcare.service.DoctorService;
import com.healthcare.service.SlotService;
import com.healthcare.service.StatisticsService;
import com.healthcare.support.ControllerTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DoctorControllerTest {

    private final DoctorService doctorService = mock(DoctorService.class);
    private final SlotService slotService = mock(SlotService.class);
    private final AppointmentService appointmentService = mock(AppointmentService.class);
    private final StatisticsService statisticsService = mock(StatisticsService.class);

    private MockMvc mockMvc;

    private DoctorResponse doctorResponse() {
        return new DoctorResponse(1L, "Dr. A", "Cardiology", 5, new BigDecimal("100.00"),
                true, Set.of(), null, null);
    }

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvc(
                new DoctorController(doctorService, slotService, appointmentService, statisticsService));
    }

    @Test
    void create_returns201() throws Exception {
        when(doctorService.create(any())).thenReturn(doctorResponse());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new DoctorRequest("Dr. A", "Cardiology", 5, new BigDecimal("100.00"), true, Set.of()));
        mockMvc.perform(post("/api/doctors").contentType("application/json").content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Dr. A"));
    }

    @Test
    void list_returns200() throws Exception {
        when(doctorService.search(any(), any(), any(), any(), any()))
                .thenReturn(new PageResponse<>(List.of(doctorResponse()), 0, 20, 1, 1, true, true));
        mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void getById_returns200() throws Exception {
        when(doctorService.getById(1L)).thenReturn(doctorResponse());
        mockMvc.perform(get("/api/doctors/1")).andExpect(status().isOk());
    }

    @Test
    void update_returns200() throws Exception {
        when(doctorService.update(anyLong(), any())).thenReturn(doctorResponse());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new DoctorRequest("Dr. A", "Cardiology", 5, new BigDecimal("100.00"), true, Set.of()));
        mockMvc.perform(put("/api/doctors/1").contentType("application/json").content(body))
                .andExpect(status().isOk());
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/api/doctors/1")).andExpect(status().isNoContent());
    }

    @Test
    void availability_returns200() throws Exception {
        when(slotService.getAvailability(anyLong(), any()))
                .thenReturn(List.of(new TimeSlotResponse(1L, 1L, LocalDate.now(), null, null, 0, 1, true)));
        mockMvc.perform(get("/api/doctors/1/availability").param("date", "2026-07-01"))
                .andExpect(status().isOk());
    }

    @Test
    void appointments_returns200() throws Exception {
        when(appointmentService.getForDoctor(anyLong(), any()))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true));
        mockMvc.perform(get("/api/doctors/1/appointments")).andExpect(status().isOk());
    }

    @Test
    void statistics_returns200() throws Exception {
        when(statisticsService.getDoctorStatistics(1L))
                .thenReturn(new DoctorStatisticsResponse(1L, 1, 1, 0, 0, 0, BigDecimal.TEN));
        mockMvc.perform(get("/api/doctors/1/statistics")).andExpect(status().isOk());
    }

    @Test
    void addLeave_returns201() throws Exception {
        when(doctorService.addLeave(anyLong(), any()))
                .thenReturn(new DoctorLeaveResponse(1L, 1L, LocalDate.now().plusDays(1), "x"));
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new DoctorLeaveRequest(LocalDate.now().plusDays(1), "x"));
        mockMvc.perform(post("/api/doctors/1/leave").contentType("application/json").content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void updateFee_returns200() throws Exception {
        when(doctorService.updateConsultationFee(anyLong(), any())).thenReturn(doctorResponse());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new ConsultationFeeUpdateRequest(new BigDecimal("200.00")));
        mockMvc.perform(put("/api/doctors/1/consultation-fee").contentType("application/json").content(body))
                .andExpect(status().isOk());
    }
}

package com.healthcare.controller;

import com.healthcare.dto.request.BookAppointmentRequest;
import com.healthcare.dto.request.RescheduleRequest;
import com.healthcare.dto.response.AppointmentResponse;
import com.healthcare.dto.response.PageResponse;
import com.healthcare.entity.enums.AppointmentStatus;
import com.healthcare.service.AppointmentService;
import com.healthcare.service.IdempotencyService;
import com.healthcare.support.ControllerTestSupport;
import com.healthcare.support.SecurityTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AppointmentControllerTest {

    private final AppointmentService appointmentService = mock(AppointmentService.class);
    private final IdempotencyService idempotencyService = mock(IdempotencyService.class);

    private MockMvc mockMvc;

    private AppointmentResponse response() {
        return new AppointmentResponse(1L, 1L, "Dr", 1L, "Pat", 2L, LocalDate.now(), LocalTime.of(10, 0),
                AppointmentStatus.BOOKED, null, null, null, null, null, null);
    }

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvc(new AppointmentController(appointmentService, idempotencyService));
        SecurityTestUtils.setPatient(1L);
    }

    @AfterEach
    void tearDown() {
        SecurityTestUtils.clear();
    }

    @Test
    void book_returns201() throws Exception {
        doReturn(response()).when(idempotencyService).execute(any(), any(), any(), any(), any());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new BookAppointmentRequest(1L, 1L, 2L, "cough"));
        mockMvc.perform(post("/api/appointments")
                        .header("Idempotency-Key", "abc")
                        .contentType("application/json").content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void search_returns200() throws Exception {
        when(appointmentService.search(any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageResponse<>(List.of(response()), 0, 20, 1, 1, true, true));
        mockMvc.perform(get("/api/appointments").param("status", "BOOKED")).andExpect(status().isOk());
    }

    @Test
    void getById_returns200() throws Exception {
        when(appointmentService.getById(1L)).thenReturn(response());
        mockMvc.perform(get("/api/appointments/1")).andExpect(status().isOk());
    }

    @Test
    void cancel_returns200() throws Exception {
        when(appointmentService.cancel(1L)).thenReturn(response());
        mockMvc.perform(put("/api/appointments/1/cancel")).andExpect(status().isOk());
    }

    @Test
    void reschedule_returns200() throws Exception {
        when(appointmentService.reschedule(anyLong(), any())).thenReturn(response());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(new RescheduleRequest(9L));
        mockMvc.perform(put("/api/appointments/1/reschedule").contentType("application/json").content(body))
                .andExpect(status().isOk());
    }

    @Test
    void complete_and_noShow_return200() throws Exception {
        when(appointmentService.complete(1L)).thenReturn(response());
        when(appointmentService.markNoShow(1L)).thenReturn(response());
        mockMvc.perform(put("/api/appointments/1/complete")).andExpect(status().isOk());
        mockMvc.perform(put("/api/appointments/1/no-show")).andExpect(status().isOk());
    }
}

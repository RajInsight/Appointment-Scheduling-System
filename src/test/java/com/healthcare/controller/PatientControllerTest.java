package com.healthcare.controller;

import com.healthcare.dto.request.PatientRequest;
import com.healthcare.dto.response.PageResponse;
import com.healthcare.dto.response.PatientResponse;
import com.healthcare.service.AppointmentService;
import com.healthcare.service.MedicalRecordService;
import com.healthcare.service.PatientService;
import com.healthcare.support.ControllerTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientControllerTest {

    private final PatientService patientService = mock(PatientService.class);
    private final AppointmentService appointmentService = mock(AppointmentService.class);
    private final MedicalRecordService medicalRecordService = mock(MedicalRecordService.class);

    private MockMvc mockMvc;

    private PatientResponse patientResponse() {
        return new PatientResponse(1L, "John", 30, "M", "555", "j@x.com", "n/a", null, null);
    }

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvc(
                new PatientController(patientService, appointmentService, medicalRecordService));
    }

    @Test
    void create_returns201() throws Exception {
        when(patientService.create(any())).thenReturn(patientResponse());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new PatientRequest("John", 30, "M", "555", "j@x.com", "n/a"));
        mockMvc.perform(post("/api/patients").contentType("application/json").content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void list_returns200() throws Exception {
        when(patientService.list(any())).thenReturn(new PageResponse<>(List.of(patientResponse()), 0, 20, 1, 1, true, true));
        mockMvc.perform(get("/api/patients")).andExpect(status().isOk());
    }

    @Test
    void getById_returns200() throws Exception {
        when(patientService.getById(1L)).thenReturn(patientResponse());
        mockMvc.perform(get("/api/patients/1")).andExpect(status().isOk());
    }

    @Test
    void update_returns200() throws Exception {
        when(patientService.update(anyLong(), any())).thenReturn(patientResponse());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new PatientRequest("John", 31, "M", "555", "j@x.com", "n/a"));
        mockMvc.perform(put("/api/patients/1").contentType("application/json").content(body))
                .andExpect(status().isOk());
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/api/patients/1")).andExpect(status().isNoContent());
    }

    @Test
    void appointments_upcoming_history_return200() throws Exception {
        PageResponse<?> empty = new PageResponse<>(List.of(), 0, 20, 0, 0, true, true);
        when(appointmentService.getForPatient(anyLong(), any())).thenReturn((PageResponse) empty);
        when(appointmentService.getUpcomingForPatient(anyLong(), any())).thenReturn((PageResponse) empty);
        when(medicalRecordService.getForPatient(anyLong(), any())).thenReturn((PageResponse) empty);
        mockMvc.perform(get("/api/patients/1/appointments")).andExpect(status().isOk());
        mockMvc.perform(get("/api/patients/1/upcoming")).andExpect(status().isOk());
        mockMvc.perform(get("/api/patients/1/history")).andExpect(status().isOk());
    }
}

package com.healthcare.controller;

import com.healthcare.dto.request.GenerateSlotRequest;
import com.healthcare.dto.request.MedicalRecordRequest;
import com.healthcare.dto.response.DoctorStatisticsResponse;
import com.healthcare.dto.response.MedicalRecordResponse;
import com.healthcare.dto.response.PageResponse;
import com.healthcare.dto.response.TimeSlotResponse;
import com.healthcare.service.MedicalRecordService;
import com.healthcare.service.SlotService;
import com.healthcare.service.StatisticsService;
import com.healthcare.support.ControllerTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OtherControllersTest {

    @Test
    void slotController_generateAndList() throws Exception {
        SlotService slotService = mock(SlotService.class);
        MockMvc mockMvc = ControllerTestSupport.mockMvc(new SlotController(slotService));
        TimeSlotResponse slot = new TimeSlotResponse(1L, 1L, LocalDate.now().plusDays(1), null, null, 0, 1, true);
        when(slotService.generateSlots(any())).thenReturn(List.of(slot));
        when(slotService.getAvailability(anyLong(), any())).thenReturn(List.of(slot));

        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new GenerateSlotRequest(1L, LocalDate.now().plusDays(1), 1));
        mockMvc.perform(post("/api/slots/generate").contentType("application/json").content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/slots/1/2026-07-01")).andExpect(status().isOk());
    }

    @Test
    void medicalRecordController_endpoints() throws Exception {
        MedicalRecordService service = mock(MedicalRecordService.class);
        MockMvc mockMvc = ControllerTestSupport.mockMvc(new MedicalRecordController(service));
        MedicalRecordResponse record = new MedicalRecordResponse(1L, 1L, "P", 1L, "D", 2L, "Flu", "Rest", "n", null, null);
        when(service.create(any())).thenReturn(record);
        when(service.getForPatient(anyLong(), any())).thenReturn(new PageResponse<>(List.of(record), 0, 20, 1, 1, true, true));
        when(service.getForDoctor(anyLong(), any())).thenReturn(new PageResponse<>(List.of(record), 0, 20, 1, 1, true, true));
        when(service.getById(1L)).thenReturn(record);

        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new MedicalRecordRequest(2L, "Flu", "Rest", "n"));
        mockMvc.perform(post("/api/medical-records").contentType("application/json").content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/medical-records/patient/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/medical-records/doctor/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/medical-records/1")).andExpect(status().isOk());
    }

    @Test
    void statisticsController_doctorStats() throws Exception {
        StatisticsService service = mock(StatisticsService.class);
        MockMvc mockMvc = ControllerTestSupport.mockMvc(new StatisticsController(service));
        when(service.getDoctorStatistics(1L))
                .thenReturn(new DoctorStatisticsResponse(1L, 5, 4, 1, 0, 2, new BigDecimal("100")));
        mockMvc.perform(get("/api/statistics/doctor/1")).andExpect(status().isOk());
    }
}

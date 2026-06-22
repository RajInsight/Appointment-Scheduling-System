package com.healthcare.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RescheduleAppointmentIT extends IntegrationTestBase {

    @Test
    void patientCanRescheduleToAnotherSlot() throws Exception {
        String adminToken = token(ADMIN, ADMIN_PW);
        String patientToken = token(PATIENT, PATIENT_PW);
        LocalDate date = workingDate(0);
        generateSlots(adminToken, date);
        long firstSlot = slotIdAt(patientToken, date, 0);
        long newSlot = slotIdAt(patientToken, date, 1);
        long appointmentId = book(patientToken, firstSlot, null);

        mockMvc.perform(put("/api/appointments/" + appointmentId + "/reschedule")
                        .header(AUTHORIZATION, "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newSlotId\":%d}".formatted(newSlot)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESCHEDULED"))
                .andExpect(jsonPath("$.data.slotId").value((int) newSlot));
    }
}

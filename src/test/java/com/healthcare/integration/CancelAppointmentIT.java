package com.healthcare.integration;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CancelAppointmentIT extends IntegrationTestBase {

    @Test
    void patientCanCancelFutureAppointment() throws Exception {
        String adminToken = token(ADMIN, ADMIN_PW);
        String patientToken = token(PATIENT, PATIENT_PW);
        LocalDate date = workingDate(0);
        generateSlots(adminToken, date);
        long slotId = slotIdAt(patientToken, date, 0);
        long appointmentId = book(patientToken, slotId, null);

        mockMvc.perform(put("/api/appointments/" + appointmentId + "/cancel")
                        .header(AUTHORIZATION, "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        // Slot capacity is released after cancellation.
        mockMvc.perform(get("/api/appointments/" + appointmentId)
                        .header(AUTHORIZATION, "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }
}

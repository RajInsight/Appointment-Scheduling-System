package com.healthcare.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MedicalRecordIT extends IntegrationTestBase {

    @Test
    void doctorCanCreateRecordAfterCompletion() throws Exception {
        String adminToken = token(ADMIN, ADMIN_PW);
        String patientToken = token(PATIENT, PATIENT_PW);
        String doctorToken = token(DOCTOR, DOCTOR_PW);
        LocalDate date = workingDate(0);
        generateSlots(adminToken, date);
        long appointmentId = book(patientToken, slotIdAt(patientToken, date, 0), null);

        mockMvc.perform(put("/api/appointments/" + appointmentId + "/complete")
                        .header(AUTHORIZATION, "Bearer " + doctorToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/medical-records").header(AUTHORIZATION, "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appointmentId\":%d,\"diagnosis\":\"Flu\",\"prescription\":\"Rest\"}"
                                .formatted(appointmentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.diagnosis").value("Flu"));
    }

    @Test
    void cannotCreateRecordForNonCompletedAppointment() throws Exception {
        String adminToken = token(ADMIN, ADMIN_PW);
        String patientToken = token(PATIENT, PATIENT_PW);
        String doctorToken = token(DOCTOR, DOCTOR_PW);
        LocalDate date = workingDate(0);
        generateSlots(adminToken, date);
        long appointmentId = book(patientToken, slotIdAt(patientToken, date, 0), null);

        mockMvc.perform(post("/api/medical-records").header(AUTHORIZATION, "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appointmentId\":%d,\"diagnosis\":\"Flu\"}".formatted(appointmentId)))
                .andExpect(status().isConflict());
    }
}

package com.healthcare.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BookAppointmentIT extends IntegrationTestBase {

    @Test
    void patientCanBookAvailableSlot() throws Exception {
        String adminToken = token(ADMIN, ADMIN_PW);
        String patientToken = token(PATIENT, PATIENT_PW);
        LocalDate date = workingDate(0);
        generateSlots(adminToken, date);
        long slotId = slotIdAt(patientToken, date, 0);

        long appointmentId = book(patientToken, slotId, null);

        org.junit.jupiter.api.Assertions.assertTrue(appointmentId > 0);
    }

    @Test
    void duplicateBookingSameDoctorAndDayIsRejected() throws Exception {
        String adminToken = token(ADMIN, ADMIN_PW);
        String patientToken = token(PATIENT, PATIENT_PW);
        LocalDate date = workingDate(0);
        generateSlots(adminToken, date);

        book(patientToken, slotIdAt(patientToken, date, 0), null);

        long otherSlot = slotIdAt(patientToken, date, 1);
        mockMvc.perform(post("/api/appointments").header(AUTHORIZATION, "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"doctorId\":%d,\"patientId\":%d,\"slotId\":%d}"
                                .formatted(DOCTOR_ID, PATIENT_ID, otherSlot)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void idempotentBookingReturnsSameAppointment() throws Exception {
        String adminToken = token(ADMIN, ADMIN_PW);
        String patientToken = token(PATIENT, PATIENT_PW);
        LocalDate date = workingDate(0);
        generateSlots(adminToken, date);
        long slotId = slotIdAt(patientToken, date, 0);

        long first = book(patientToken, slotId, "key-123");
        long second = book(patientToken, slotId, "key-123");

        org.junit.jupiter.api.Assertions.assertEquals(first, second);
    }
}

package com.healthcare.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.AbstractPostgresTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base for end-to-end HTTP tests against a real PostgreSQL container using the
 * Flyway-seeded demo accounts. Each subclass generates slots on its own date to
 * stay independent.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class IntegrationTestBase extends AbstractPostgresTest {

    protected static final String ADMIN = "admin";
    protected static final String ADMIN_PW = "Admin@123";
    protected static final String DOCTOR = "dr.house";
    protected static final String DOCTOR_PW = "Doctor@123";
    protected static final String PATIENT = "jdoe";
    protected static final String PATIENT_PW = "Patient@123";

    protected static final long DOCTOR_ID = 1L;
    protected static final long PATIENT_ID = 1L;

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;

    protected String token(String username, String password) throws Exception {
        String body = "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password);
        String json = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).path("data").path("accessToken").asText();
    }

    protected JsonNode read(String json) throws Exception {
        return objectMapper.readTree(json);
    }

    protected LocalDate workingDate(int weeksAhead) {
        LocalDate date = LocalDate.now().plusDays(1).plusWeeks(weeksAhead);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    protected void generateSlots(String adminToken, LocalDate date) throws Exception {
        mockMvc.perform(post("/api/slots/generate").header(AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"doctorId\":%d,\"date\":\"%s\"}".formatted(DOCTOR_ID, date)))
                .andExpect(status().isCreated());
    }

    protected long slotIdAt(String token, LocalDate date, int index) throws Exception {
        String json = mockMvc.perform(get("/api/slots/%d/%s".formatted(DOCTOR_ID, date))
                        .header(AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return read(json).path("data").get(index).path("id").asLong();
    }

    protected long book(String patientToken, long slotId, String idempotencyKey) throws Exception {
        var request = post("/api/appointments").header(AUTHORIZATION, "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"doctorId\":%d,\"patientId\":%d,\"slotId\":%d,\"symptoms\":\"cough\"}"
                        .formatted(DOCTOR_ID, PATIENT_ID, slotId));
        if (idempotencyKey != null) {
            request = request.header("Idempotency-Key", idempotencyKey);
        }
        String json = mockMvc.perform(request).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return read(json).path("data").path("id").asLong();
    }
}

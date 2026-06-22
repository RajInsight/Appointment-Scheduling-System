package com.healthcare.security;

import com.healthcare.config.JwtProperties;
import com.healthcare.entity.User;
import com.healthcare.entity.enums.Role;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("dGVzdC1zZWNyZXQta2V5LWZvci1hcHBvaW50bWVudC1zY2hlZHVsaW5nLXN5c3RlbS0yNTYtYml0cyEhMTIz");
        properties.setIssuer("appointment-scheduling-system-test");
        jwtService = new JwtService(properties);
    }

    private User doctorUser() {
        User user = User.builder().username("dr.house").role(Role.DOCTOR).doctorId(7L).build();
        user.setId(3L);
        return user;
    }

    @Test
    void accessToken_roundTripsClaimsToPrincipal() {
        String token = jwtService.generateAccessToken(doctorUser());
        Claims claims = jwtService.parseClaims(token);

        assertThat(jwtService.isAccessToken(claims)).isTrue();
        assertThat(jwtService.isRefreshToken(claims)).isFalse();

        UserPrincipal principal = jwtService.toPrincipal(claims);
        assertThat(principal.getUsername()).isEqualTo("dr.house");
        assertThat(principal.getId()).isEqualTo(3L);
        assertThat(principal.getRole()).isEqualTo(Role.DOCTOR);
        assertThat(principal.getDoctorId()).isEqualTo(7L);
        assertThat(principal.getPatientId()).isNull();
    }

    @Test
    void refreshToken_isMarkedAsRefresh() {
        String token = jwtService.generateRefreshToken(doctorUser());
        Claims claims = jwtService.parseClaims(token);
        assertThat(jwtService.isRefreshToken(claims)).isTrue();
        assertThat(jwtService.isAccessToken(claims)).isFalse();
    }

    @Test
    void patientSentinel_isMappedToNullDoctorId() {
        User patient = User.builder().username("jdoe").role(Role.PATIENT).patientId(5L).build();
        patient.setId(2L);
        UserPrincipal principal = jwtService.toPrincipal(jwtService.parseClaims(jwtService.generateAccessToken(patient)));
        assertThat(principal.getPatientId()).isEqualTo(5L);
        assertThat(principal.getDoctorId()).isNull();
    }
}

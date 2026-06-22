package com.healthcare.controller;

import com.healthcare.dto.request.CreateStaffRequest;
import com.healthcare.dto.request.LoginRequest;
import com.healthcare.dto.request.RefreshTokenRequest;
import com.healthcare.dto.request.RegisterRequest;
import com.healthcare.dto.response.AuthResponse;
import com.healthcare.entity.enums.Role;
import com.healthcare.service.AuthService;
import com.healthcare.support.ControllerTestSupport;
import com.healthcare.support.SecurityTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTest {

    private final AuthService authService = mock(AuthService.class);
    private MockMvc mockMvc;

    private AuthResponse authResponse() {
        return new AuthResponse("access", "refresh", "Bearer", 900_000L, "admin", Role.ADMIN, null, null);
    }

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvc(new AuthController(authService));
    }

    @AfterEach
    void tearDown() {
        SecurityTestUtils.clear();
    }

    @Test
    void register_returns201() throws Exception {
        when(authService.register(any())).thenReturn(authResponse());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new RegisterRequest("jdoe", "secret1", "John", 30, "M", "5", "j@x.com"));
        mockMvc.perform(post("/api/auth/register").contentType("application/json").content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void login_returns200() throws Exception {
        when(authService.login(any())).thenReturn(authResponse());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(new LoginRequest("admin", "Admin@123"));
        mockMvc.perform(post("/api/auth/login").contentType("application/json").content(body))
                .andExpect(status().isOk());
    }

    @Test
    void refresh_returns200() throws Exception {
        when(authService.refresh(any())).thenReturn(authResponse());
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(new RefreshTokenRequest("refresh"));
        mockMvc.perform(post("/api/auth/refresh").contentType("application/json").content(body))
                .andExpect(status().isOk());
    }

    @Test
    void createStaff_returns201() throws Exception {
        when(authService.createStaff(any())).thenReturn(5L);
        String body = ControllerTestSupport.OBJECT_MAPPER.writeValueAsString(
                new CreateStaffRequest("dr.x", "secret1", Role.DOCTOR, 1L));
        mockMvc.perform(post("/api/auth/staff").contentType("application/json").content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void logout_returns200() throws Exception {
        SecurityTestUtils.setAdmin();
        mockMvc.perform(post("/api/auth/logout")).andExpect(status().isOk());
    }
}

package com.healthcare.service;

import com.healthcare.config.JwtProperties;
import com.healthcare.dto.request.CreateStaffRequest;
import com.healthcare.dto.request.LoginRequest;
import com.healthcare.dto.request.RefreshTokenRequest;
import com.healthcare.dto.request.RegisterRequest;
import com.healthcare.dto.response.AuthResponse;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.Patient;
import com.healthcare.entity.RefreshToken;
import com.healthcare.entity.User;
import com.healthcare.entity.enums.Role;
import com.healthcare.exception.BusinessException;
import com.healthcare.exception.DuplicateResourceException;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.RefreshTokenRepository;
import com.healthcare.repository.UserRepository;
import com.healthcare.security.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authenticationManager;

    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(userRepository, patientRepository, doctorRepository, refreshTokenRepository,
                passwordEncoder, jwtService, new JwtProperties(), authenticationManager);
        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(jwtService.generateAccessToken(any())).thenReturn("access-token");
        when(jwtService.generateRefreshToken(any())).thenReturn("refresh-token");
        when(jwtService.getAccessTokenExpirationMs()).thenReturn(900_000L);
    }

    @Test
    void register_createsPatientUserAndIssuesTokens() {
        when(userRepository.existsByUsername("jdoe")).thenReturn(false);
        when(patientRepository.save(any())).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(2L);
            return p;
        });
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = service.register(new RegisterRequest("jdoe", "secret1", "John", 30, "M", "5", "j@x.com"));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.role()).isEqualTo(Role.PATIENT);
        assertThat(response.patientId()).isEqualTo(2L);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void register_throwsWhenUsernameTaken() {
        when(userRepository.existsByUsername("jdoe")).thenReturn(true);
        assertThatThrownBy(() -> service.register(
                new RegisterRequest("jdoe", "secret1", "John", 30, "M", "5", "j@x.com")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void login_authenticatesAndIssuesTokens() {
        User user = User.builder().username("admin").role(Role.ADMIN).build();
        user.setId(1L);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        AuthResponse response = service.login(new LoginRequest("admin", "pw"));

        assertThat(response.role()).isEqualTo(Role.ADMIN);
        verify(authenticationManager).authenticate(any());
    }

    @Test
    void refresh_rotatesTokenWhenValid() {
        User user = User.builder().username("admin").role(Role.ADMIN).build();
        user.setId(1L);
        RefreshToken stored = RefreshToken.builder()
                .token("refresh-token").user(user)
                .expiresAt(Instant.now().plusSeconds(1000)).revoked(false).build();
        Claims claims = org.mockito.Mockito.mock(Claims.class);
        when(jwtService.parseClaims("refresh-token")).thenReturn(claims);
        when(jwtService.isRefreshToken(claims)).thenReturn(true);
        when(refreshTokenRepository.findByToken("refresh-token")).thenReturn(Optional.of(stored));

        AuthResponse response = service.refresh(new RefreshTokenRequest("refresh-token"));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(stored.isRevoked()).isTrue();
    }

    @Test
    void refresh_throwsWhenTokenRevoked() {
        User user = User.builder().username("admin").role(Role.ADMIN).build();
        RefreshToken stored = RefreshToken.builder()
                .token("refresh-token").user(user)
                .expiresAt(Instant.now().plusSeconds(1000)).revoked(true).build();
        Claims claims = org.mockito.Mockito.mock(Claims.class);
        when(jwtService.parseClaims("refresh-token")).thenReturn(claims);
        when(jwtService.isRefreshToken(claims)).thenReturn(true);
        when(refreshTokenRepository.findByToken("refresh-token")).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> service.refresh(new RefreshTokenRequest("refresh-token")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createStaff_createsDoctorAccount() {
        when(userRepository.existsByUsername("dr.x")).thenReturn(false);
        Doctor doctor = new Doctor();
        doctor.setId(7L);
        when(doctorRepository.findById(7L)).thenReturn(Optional.of(doctor));
        when(userRepository.save(any())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(11L);
            return u;
        });

        Long id = service.createStaff(new CreateStaffRequest("dr.x", "secret1", Role.DOCTOR, 7L));

        assertThat(id).isEqualTo(11L);
    }

    @Test
    void createStaff_rejectsPatientRole() {
        when(userRepository.existsByUsername("p")).thenReturn(false);
        assertThatThrownBy(() -> service.createStaff(new CreateStaffRequest("p", "secret1", Role.PATIENT, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createStaff_requiresDoctorIdForDoctor() {
        when(userRepository.existsByUsername("dr.y")).thenReturn(false);
        assertThatThrownBy(() -> service.createStaff(new CreateStaffRequest("dr.y", "secret1", Role.DOCTOR, null)))
                .isInstanceOf(BusinessException.class);
    }
}

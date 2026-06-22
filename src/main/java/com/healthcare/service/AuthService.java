package com.healthcare.service;

import com.healthcare.config.JwtProperties;
import com.healthcare.dto.request.CreateStaffRequest;
import com.healthcare.dto.request.LoginRequest;
import com.healthcare.dto.request.RefreshTokenRequest;
import com.healthcare.dto.request.RegisterRequest;
import com.healthcare.dto.response.AuthResponse;
import com.healthcare.entity.Patient;
import com.healthcare.entity.RefreshToken;
import com.healthcare.entity.User;
import com.healthcare.entity.enums.Role;
import com.healthcare.exception.BusinessException;
import com.healthcare.exception.DoctorNotFoundException;
import com.healthcare.exception.DuplicateResourceException;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.RefreshTokenRepository;
import com.healthcare.repository.UserRepository;
import com.healthcare.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       PatientRepository patientRepository,
                       DoctorRepository doctorRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       JwtProperties jwtProperties,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.authenticationManager = authenticationManager;
    }

    public AuthResponse register(RegisterRequest request) {
        ensureUsernameAvailable(request.username());

        Patient patient = Patient.builder()
                .name(request.name())
                .age(request.age())
                .gender(request.gender())
                .phone(request.phone())
                .email(request.email())
                .build();
        patient = patientRepository.save(patient);

        User user = User.builder()
                .username(request.username())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.PATIENT)
                .patientId(patient.getId())
                .enabled(true)
                .build();
        user = userRepository.save(user);

        return issueTokens(user);
    }

    public Long createStaff(CreateStaffRequest request) {
        ensureUsernameAvailable(request.username());
        if (request.role() == Role.PATIENT) {
            throw new BusinessException("Use /api/auth/register for patient accounts");
        }
        Long doctorId = null;
        if (request.role() == Role.DOCTOR) {
            if (request.doctorId() == null) {
                throw new BusinessException("doctorId is required for a DOCTOR account");
            }
            doctorRepository.findById(request.doctorId())
                    .orElseThrow(() -> new DoctorNotFoundException(request.doctorId()));
            doctorId = request.doctorId();
        }

        User user = User.builder()
                .username(request.username())
                .password(passwordEncoder.encode(request.password()))
                .role(request.role())
                .doctorId(doctorId)
                .enabled(true)
                .build();
        return userRepository.save(user).getId();
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new ResourceNotFoundException("User", request.username()));
        return issueTokens(user);
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        Claims claims;
        try {
            claims = jwtService.parseClaims(request.refreshToken());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BusinessException("Invalid or expired refresh token");
        }
        if (!jwtService.isRefreshToken(claims)) {
            throw new BusinessException("Provided token is not a refresh token");
        }

        RefreshToken stored = refreshTokenRepository.findByToken(request.refreshToken())
                .orElseThrow(() -> new BusinessException("Refresh token not recognized"));
        if (!stored.isActive(Instant.now())) {
            throw new BusinessException("Refresh token has been revoked or expired");
        }

        // Rotate: revoke the used token before issuing a new pair.
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        return issueTokens(stored.getUser());
    }

    public void logout(String username) {
        userRepository.findByUsername(username)
                .ifPresent(refreshTokenRepository::revokeAllForUser);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        refreshTokenRepository.save(RefreshToken.builder()
                .token(refreshToken)
                .user(user)
                .expiresAt(Instant.now().plusMillis(jwtProperties.getRefreshTokenExpirationMs()))
                .revoked(false)
                .createdAt(Instant.now())
                .build());

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getAccessTokenExpirationMs(),
                user.getUsername(),
                user.getRole(),
                user.getDoctorId(),
                user.getPatientId());
    }

    private void ensureUsernameAvailable(String username) {
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username already taken: " + username);
        }
    }
}

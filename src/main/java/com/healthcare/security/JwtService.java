package com.healthcare.security;

import com.healthcare.config.JwtProperties;
import com.healthcare.entity.User;
import com.healthcare.entity.enums.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_UID = "uid";
    public static final String CLAIM_DOCTOR_ID = "doctorId";
    public static final String CLAIM_PATIENT_ID = "patientId";
    public static final String CLAIM_TYPE = "type";
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.getSecret()));
    }

    public String generateAccessToken(User user) {
        return buildToken(user, TYPE_ACCESS, properties.getAccessTokenExpirationMs());
    }

    public String generateRefreshToken(User user) {
        return buildToken(user, TYPE_REFRESH, properties.getRefreshTokenExpirationMs());
    }

    private String buildToken(User user, String type, long ttlMs) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getUsername())
                .issuer(properties.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(ttlMs)))
                .claims(Map.of(
                        CLAIM_TYPE, type,
                        CLAIM_UID, user.getId(),
                        CLAIM_ROLE, user.getRole().name(),
                        CLAIM_DOCTOR_ID, user.getDoctorId() == null ? -1L : user.getDoctorId(),
                        CLAIM_PATIENT_ID, user.getPatientId() == null ? -1L : user.getPatientId()))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(properties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isAccessToken(Claims claims) {
        return TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class));
    }

    public boolean isRefreshToken(Claims claims) {
        return TYPE_REFRESH.equals(claims.get(CLAIM_TYPE, String.class));
    }

    public UserPrincipal toPrincipal(Claims claims) {
        Role role = Role.valueOf(claims.get(CLAIM_ROLE, String.class));
        return new UserPrincipal(
                asLong(claims.get(CLAIM_UID)),
                claims.getSubject(),
                null,
                role,
                nullIfSentinel(asLong(claims.get(CLAIM_DOCTOR_ID))),
                nullIfSentinel(asLong(claims.get(CLAIM_PATIENT_ID))),
                true);
    }

    public long getAccessTokenExpirationMs() {
        return properties.getAccessTokenExpirationMs();
    }

    private static Long asLong(Object value) {
        return value instanceof Number n ? n.longValue() : null;
    }

    private static Long nullIfSentinel(Long value) {
        return value == null || value < 0 ? null : value;
    }
}

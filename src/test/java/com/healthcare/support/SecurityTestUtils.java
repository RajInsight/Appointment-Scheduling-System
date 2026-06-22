package com.healthcare.support;

import com.healthcare.entity.enums.Role;
import com.healthcare.security.UserPrincipal;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Helpers to set/clear the {@link SecurityContextHolder} principal in unit tests
 * for services that perform resource-based authorization via SecurityUtils.
 */
public final class SecurityTestUtils {

    private SecurityTestUtils() {
    }

    public static UserPrincipal setPrincipal(Long id, Role role, Long doctorId, Long patientId) {
        UserPrincipal principal = new UserPrincipal(id, role.name().toLowerCase(), null, role, doctorId, patientId, true);
        var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
        return principal;
    }

    public static void setAdmin() {
        setPrincipal(1L, Role.ADMIN, null, null);
    }

    public static void setDoctor(Long doctorId) {
        setPrincipal(10L, Role.DOCTOR, doctorId, null);
    }

    public static void setPatient(Long patientId) {
        setPrincipal(20L, Role.PATIENT, null, patientId);
    }

    public static void clear() {
        SecurityContextHolder.clearContext();
    }
}

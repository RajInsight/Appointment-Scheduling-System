package com.healthcare.security;

import com.healthcare.entity.enums.Role;
import com.healthcare.exception.ForbiddenException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Helpers for role and resource-based authorization checks inside services.
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<UserPrincipal> getCurrentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }

    public static UserPrincipal requirePrincipal() {
        return getCurrentPrincipal()
                .orElseThrow(() -> new ForbiddenException("No authenticated user in context"));
    }

    public static boolean isAdmin() {
        return getCurrentPrincipal().map(p -> p.getRole() == Role.ADMIN).orElse(false);
    }

    public static boolean hasRole(Role role) {
        return getCurrentPrincipal().map(p -> p.getRole() == role).orElse(false);
    }

    /**
     * Allows the action when the caller is ADMIN or the owning doctor.
     */
    public static void requireDoctorAccess(Long doctorId) {
        UserPrincipal principal = requirePrincipal();
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        if (principal.getRole() == Role.DOCTOR && doctorId != null && doctorId.equals(principal.getDoctorId())) {
            return;
        }
        throw new ForbiddenException("You may only access your own doctor resources");
    }

    /**
     * Allows the action when the caller is ADMIN or the owning patient.
     */
    public static void requirePatientAccess(Long patientId) {
        UserPrincipal principal = requirePrincipal();
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        if (principal.getRole() == Role.PATIENT && patientId != null && patientId.equals(principal.getPatientId())) {
            return;
        }
        throw new ForbiddenException("You may only access your own patient resources");
    }
}

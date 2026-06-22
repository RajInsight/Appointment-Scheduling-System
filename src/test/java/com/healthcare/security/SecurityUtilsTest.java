package com.healthcare.security;

import com.healthcare.entity.enums.Role;
import com.healthcare.exception.ForbiddenException;
import com.healthcare.support.SecurityTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityUtilsTest {

    @AfterEach
    void tearDown() {
        SecurityTestUtils.clear();
    }

    @Test
    void requirePrincipal_throwsWhenUnauthenticated() {
        assertThatThrownBy(SecurityUtils::requirePrincipal).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void isAdmin_trueForAdmin() {
        SecurityTestUtils.setAdmin();
        assertThat(SecurityUtils.isAdmin()).isTrue();
        assertThat(SecurityUtils.hasRole(Role.ADMIN)).isTrue();
    }

    @Test
    void requireDoctorAccess_allowsAdminAndOwner_deniesOthers() {
        SecurityTestUtils.setAdmin();
        assertThatCode(() -> SecurityUtils.requireDoctorAccess(5L)).doesNotThrowAnyException();

        SecurityTestUtils.setDoctor(5L);
        assertThatCode(() -> SecurityUtils.requireDoctorAccess(5L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> SecurityUtils.requireDoctorAccess(6L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requirePatientAccess_allowsOwner_deniesOthers() {
        SecurityTestUtils.setPatient(8L);
        assertThatCode(() -> SecurityUtils.requirePatientAccess(8L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> SecurityUtils.requirePatientAccess(9L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void doctorCannotUsePatientAccess() {
        SecurityTestUtils.setDoctor(5L);
        assertThatThrownBy(() -> SecurityUtils.requirePatientAccess(5L)).isInstanceOf(ForbiddenException.class);
    }
}

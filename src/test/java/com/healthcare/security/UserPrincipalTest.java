package com.healthcare.security;

import com.healthcare.entity.User;
import com.healthcare.entity.enums.Role;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserPrincipalTest {

    @Test
    void fromEntity_copiesFieldsAndExposesRoleAuthority() {
        User user = User.builder()
                .username("dr.house").password("hash").role(Role.DOCTOR).doctorId(7L).enabled(true).build();
        user.setId(3L);

        UserPrincipal principal = UserPrincipal.fromEntity(user);

        assertThat(principal.getId()).isEqualTo(3L);
        assertThat(principal.getUsername()).isEqualTo("dr.house");
        assertThat(principal.getPassword()).isEqualTo("hash");
        assertThat(principal.getDoctorId()).isEqualTo(7L);
        assertThat(principal.isEnabled()).isTrue();
        assertThat(principal.isAccountNonExpired()).isTrue();
        assertThat(principal.isAccountNonLocked()).isTrue();
        assertThat(principal.isCredentialsNonExpired()).isTrue();
        assertThat(principal.getAuthorities())
                .extracting("authority").containsExactly("ROLE_DOCTOR");
    }
}

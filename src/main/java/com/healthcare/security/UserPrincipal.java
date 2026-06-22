package com.healthcare.security;

import com.healthcare.entity.User;
import com.healthcare.entity.enums.Role;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Authenticated principal carrying identity plus the linked doctor/patient ids
 * used for resource-based authorization. Reconstructable from JWT claims so no
 * per-request database lookup is required.
 */
@Getter
public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String username;
    private final transient String password;
    private final Role role;
    private final Long doctorId;
    private final Long patientId;
    private final boolean enabled;

    public UserPrincipal(Long id, String username, String password, Role role,
                         Long doctorId, Long patientId, boolean enabled) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.role = role;
        this.doctorId = doctorId;
        this.patientId = patientId;
        this.enabled = enabled;
    }

    public static UserPrincipal fromEntity(User user) {
        return new UserPrincipal(user.getId(), user.getUsername(), user.getPassword(),
                user.getRole(), user.getDoctorId(), user.getPatientId(), user.isEnabled());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}

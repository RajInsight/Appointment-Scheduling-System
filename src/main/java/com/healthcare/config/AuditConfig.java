package com.healthcare.config;

import com.healthcare.constants.AppConstants;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Populates {@code @CreatedBy}/{@code @LastModifiedBy} from the authenticated
 * JWT principal, falling back to a system auditor for unauthenticated flows
 * (migrations, schedulers, seed data).
 */
@Configuration
@EnableJpaAuditing
public class AuditConfig {

    @Bean
    public AuditorAware<String> auditorAware() {
        return () -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null
                    || !authentication.isAuthenticated()
                    || "anonymousUser".equals(authentication.getPrincipal())) {
                return Optional.of(AppConstants.SYSTEM_AUDITOR);
            }
            return Optional.of(authentication.getName());
        };
    }
}
